package ru.bell.services;

import ru.bell.constant.CarStatus;
import ru.bell.dao.CarsDao;
import ru.bell.model.Car;
//import ru.bell.repo.CarRepo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static ru.bell.config.AsyncExecutor.submitIo;
import static ru.bell.db.ConnectionManager.getConnection;
import static ru.bell.validate.InputValidation.vinValidation;
import static ru.bell.util.JsonFileUtils.readJsonArray;

/**
 * Сервис для работы с автомобилями.
 * <p>
 * Отвечает за:
 * <ul>
 *   <li>загрузку списка автомобилей из JSON-файла;</li>
 *   <li>добавление автомобилей;</li>
 *   <li>поиск автомобилей по различным параметрам;</li>
 *   <li>проверку и изменение статуса автомобиля для лизинга;</li>
 *   <li>сохранение изменений в файл.</li>
 * </ul>
 */
public class CarService {

//    private final CopyOnWriteArrayList<Car> cars = new CopyOnWriteArrayList<>();
    private final AtomicBoolean loaded = new AtomicBoolean(false);

    private final CarsDao carsDao;

    /**
     * Путь к JSON-файлу, содержащему список автомобилей.
     */
    private final String path_to_car_file = "src/main/cars.json";

    /**
     * Создаёт экземпляр сервиса автомобилей.
     * <p>
     * При инициализации загружает список автомобилей
     * из JSON-файла.
     */
    public CarService() {

        this.carsDao = new CarsDao(getConnection());

        // Thread + Runnable (по заданию)
        Thread loader = new Thread(new Runnable() {
            @Override
            public void run() {
//                List<Car> data = readJsonArray(path_to_car_file, Car.class);
//                cars.addAll(data);
                loaded.set(true);
            }
        }, "cars-loader");
        loader.start();
    }

    public boolean isLoaded() {
        return loaded.get();
    }

    public boolean ensureLoadedOrMessage() {
        if (!isLoaded()) {
            System.out.println("Данные ещё загружаются, пожалуйста подождите...");
            return false;
        }
        return true;
    }

    /**
     * Проверяем существование автомобиля по введёному VIN
     * @param vin - VIN авто
     * @return true, если авто найден
     */
    public boolean existsVin(String vin) {
        if (!ensureLoadedOrMessage()) return false;
        return carsDao.findByVin(vin).isPresent();
    }

//    public Optional<Car> findByVin(String vin) {
//        if (!ensureLoadedOrMessage()) return Optional.empty();
//        if (!vinValidation(vin)) return Optional.empty();
//        return cars.stream()
//                .filter(c -> c.getVin().equals(vin))
//                .findFirst();
//    }

    public Optional<Car> getCarByVin(String vin) {
        if (!ensureLoadedOrMessage()) return Optional.empty();
        if (!vinValidation(vin)) return Optional.empty();
        return carsDao.findByVin(vin);
    }

    /**
     * Добавляет новый автомобиль в список и сохраняет изменения в файл.
     *
     * @param vin   VIN-номер автомобиля
     * @param brand марка автомобиля
     * @param model модель автомобиля
     * @param year  год выпуска
     * @param price цена автомобиля
     * @return добавленный объект {@link Car}
     */
    public Car addCar(String vin, String brand, String model, Integer year, BigDecimal price) {
        if (!ensureLoadedOrMessage()) return null;

        if (!vinValidation(vin)) {
            System.out.println("Vin введён некорректно");
            return null;
        }
        if (existsVin(vin)) {
        System.out.println("Vin не уникален");
        return null;
        }
        if (price == null || price.signum() <= 0) {
            System.out.println("Стоимость введена некорректно");
            return null;
        }

        Car newCar = new Car(vin, brand, model, year, price);
        saveCar(newCar);
        return newCar;
    }

    /**
     * Возвращает список всех автомобилей.
     * <p>
     * Возвращаемый список является неизменяемой копией
     * внутренней коллекции.
     *
     * @return неизменяемый список автомобилей
     */
    public List<Car> viewCars() {
        if (!ensureLoadedOrMessage()) return List.of();
        return List.copyOf(carsDao.returnAllCars());
    }

    /**
     * Выполняет поиск автомобилей по строковому параметру.
     * <p>
     * Формат параметра:
     * <ul>
     *   <li>одно значение — поиск по марке, модели или году;</li>
     *   <li>три значения через пробел — поиск по марке, модели и году.</li>
     * </ul>
     *
     * @param parameter строка параметров поиска
     * @return список найденных автомобилей
     */
    public List<Car> searchCar(String parameter) {
        if (!ensureLoadedOrMessage()) return List.of();
        if (parameter == null || parameter.isBlank()) return List.of();

        return carsDao.searchCars(parameter.trim());
    }

    /**
     * Меняем статус найденного по VIN авто на статус В лизинге
     * @param vin - VIN авто
     */
    public void setLeasingStatus(String vin) {
        if (!ensureLoadedOrMessage()) return;

            Car car = carsDao.findByVin(vin).orElse(null);
            if (car == null) {
                System.out.println("Автомобиль с таким vin не найден");
                return;
            }
            car.setStatusAboutLeasing(CarStatus.IN_LEASING);

        saveVinAndStatus(vin, car.getStatusAboutLeasing().name());
    }

    public void returnToAvailableAsync(String vin) {
        submitIo(() -> returnToAvailable(vin));
    }

    public void returnToAvailable(String vin) {
        //if (!ensureLoadedOrMessage()) return;
        if (vin == null || vin.isBlank()) {
            System.out.println("Некорректный VIN");
            return;
        }

        boolean updated = false;

            Car car = carsDao.findByVin(vin).orElse(null);
            if (car == null) {
                System.out.println("Автомобиль с таким VIN не найден");
                return;
            }
            if (car.getStatusAboutLeasing() != CarStatus.AVAILABLE_FOR_LEASING) {
                car.setStatusAboutLeasing(CarStatus.AVAILABLE_FOR_LEASING);
                updated = true;
            }

        if (updated) {
            saveVinAndStatus(vin, CarStatus.AVAILABLE_FOR_LEASING.name());
        }
    }

    public void saveVinAndStatus(String vin, String status) {
        submitIo(() -> carsDao.updateStatusLeasing(vin, status));
    }

    public void saveCar(Car car) {
        submitIo(()-> carsDao.addCar(car));
    }

    /**
     * Возвращает список автомобилей, доступных для лизинга.
     *
     * @return список автомобилей со статусом
     * {@link CarStatus#AVAILABLE_FOR_LEASING}
     */
    public List<Car> getAvailableCars() {
        if (!ensureLoadedOrMessage()) return List.of();
        return carsDao.getAvailableCars().stream()
                .filter(x-> x.getStatusAboutLeasing() == CarStatus.AVAILABLE_FOR_LEASING)
                .toList();
    }

    /**
     * Метод удаляет автомобиль из БД
     * @param vin - VIN автомобиля
     */
    public void deleteCar(String vin) {
        if (!vinValidation(vin)) {
            System.out.println("Ввели некорректный VIN");
            return;
        }
        carsDao.deleteCarFromBD(vin);
    }
}
