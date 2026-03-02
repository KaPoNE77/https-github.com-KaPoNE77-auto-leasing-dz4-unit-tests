package ru.bell.ui;

import ru.bell.constant.CarStatus;
import ru.bell.model.Car;
import ru.bell.services.CarService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;
import static ru.bell.validate.InputValidation.vinValidation;
import static ru.bell.validate.InputValidation.yearValidation;

/**
 * Консольное меню для работы с автомобилями.
 * <p>
 * Обеспечивает пользовательский интерфейс для:
 * <ul>
 *   <li>добавления автомобилей;</li>
 *   <li>просмотра списка автомобилей;</li>
 *   <li>поиска автомобилей по заданным критериям.</li>
 * </ul>
 * Взаимодействие с данными осуществляется через {@link CarService}.
 */
public class CarMenu {

    /**
     * Сервис для работы с автомобилями.
     */
    private final CarService carService;

    /**
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);


    /**
     * Создаёт экземпляр меню автомобилей.
     *
     * @param carService сервис автомобилей
     */
    public CarMenu(CarService carService) {
        this.carService = carService;
    }

    /**
     * Выводит текст меню для работы с автомобилями.
     */
    public void menuMessage() {
        System.out.println("""
                
                   === АВТОМОБИЛИ ===
                1. Добавить автомобиль
                2. Список всех автомобилей
                3. Поиск по критериям
                4. Удаление автомобиля
                0. Назад
                  Выберите действие:
                """);
    }

    private Integer readInt() {
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Метод ввода стоимости автомобиля
     * @return стоимость автомобиля
     */
    private BigDecimal readBigDecimal() {
        try {
            String input = scanner.nextLine();
            if (input == null) return null;
            input = input.trim().replace(" ", "")
                    .replace(",", ".");
            return new BigDecimal(input);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Запускает основной цикл меню автомобилей.
     * <p>
     * В зависимости от выбора пользователя выполняет соответствующее действие.
     * Цикл завершается при выборе пункта «0».
     */
    public void carMenu() {
        boolean running = true;

        while (running) {
            menuMessage();

            Integer choice = readInt();
            if (choice == null) {
                System.out.println("Введите число");
                continue;
            }

            switch (choice) {
                case 1:
                    contextForAddCar();
                    break;
                case 2:
                    List<Car> viewed = carService.viewCars();
                    if (viewed.isEmpty()) break;
                    for (int i = 0; i < viewed.size(); i++) {
                        System.out.println((i + 1) + ". " + viewed.get(i));
                    }
                    break;
                case 3:
                    System.out.println("Введите один из параметров: бренд, модель или год");
                    String param = scanner.nextLine();
                    List<Car> searched = carService.searchCar(param);
                    if (searched == null || searched.isEmpty()) {
                        System.out.println("Автомобиль не найден");
                    } else {
                        searched.forEach(System.out::println);
                    }
                    break;
                case 4:
                    System.out.println("Введите VIN автомобиля");
                    String vinCar = scanner.nextLine().trim();
                    carService.deleteCar(vinCar);
                    break;
                case 0:
                    running = false;
                    break;
                default:
                    System.out.println(NOT_FOUND_REPEAT);
            }
        }
    }

    /**
     * Контекст добавления нового автомобиля.
     * <p>
     * Запрашивает у пользователя данные автомобиля,
     * выполняет валидацию VIN и года выпуска,
     * проверяет уникальность VIN и при успешной проверке
     * добавляет автомобиль через {@link CarService}.
     * <p>
     * При некорректном вводе VIN метод вызывает сам себя повторно.
     */
    public void contextForAddCar() {

        if (!carService.isLoaded()) {
            System.out.println("Данные ещё загружаются, пожалуйста, подождите...");
            return;
        }

        while (true) {
            System.out.println("\n=== Добавление нового автомобиля ===");

            System.out.println("Введите VIN:");
            String vin = scanner.nextLine().trim();

            if (!vinValidation(vin)) {
                System.out.println("VIN введён некорректно");
                continue;
            }
            if (carService.existsVin(vin)) {
                System.out.println("VIN не уникален");
                continue;
            }

            System.out.println("Марка:");
            String brand = scanner.nextLine().trim();

            System.out.println("Модель:");
            String model = scanner.nextLine().trim();

            System.out.println("Год выпуска:");
            Integer year = readInt();
            if (year == null || !yearValidation(year)) {
                System.out.println("Год введён некорректно");
                continue;
            }

            System.out.println("Стоимость:");
            BigDecimal price = readBigDecimal();
            if (price == null || price.signum() <= 0) {
                System.out.println("Стоимость введена некорректно");
                continue;
            }

            Car car = carService.addCar(vin, brand, model, year, price);
            if (car == null) return;

            System.out.printf("Автомобиль добавлен! %s%n",
                    car.getStatusAboutLeasing() == CarStatus.AVAILABLE_FOR_LEASING
                            ? "Статус: доступен"
                            : "В лизинге");
            return;


        }
    }
}