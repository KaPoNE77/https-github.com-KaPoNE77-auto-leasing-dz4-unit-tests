package ru.bell.unit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.bell.constant.CarStatus;
import ru.bell.dao.CarsDao;
import ru.bell.dao.CustomersDao;
import ru.bell.model.Car;
import ru.bell.model.Customer;
import ru.bell.services.CarService;
import ru.bell.services.CustomerService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static ru.bell.db.ConnectionManager.getConnection;
import static ru.bell.validate.InputValidation.*;

/**
 * Тестовый класс
 */
@ExtendWith(MockitoExtension.class)
class UnitTests {

    private static final Logger logger = LoggerFactory.getLogger(UnitTests.class);

    @Test
    public void GetAvailableCarsTests() {

        CarsDao carsDao = mock(CarsDao.class);
        CarService carService = new CarService(carsDao);
        // Создание тестового автомобиля
        logger.info("Создали первый авто");
        Car car1 = new Car("JUF12345618QZ9BR8", "Volvo", "XC90", 2018, new BigDecimal("8700"));
        car1.setStatusAboutLeasing(CarStatus.AVAILABLE_FOR_LEASING);
        logger.info("Создали второй авто");
        Car car2 = new Car("JUF12345618QZ9BR2", "AUDI", "RS6", 2024, new BigDecimal("15700"));
        car2.setStatusAboutLeasing(CarStatus.IN_LEASING);

        List<Car> carsList = List.of(car1, car2);
        // мокируем DAO, а не сервис
        when(carsDao.getAvailableCars()).thenReturn(carsList);

        // Вызов тестируемого метода
        logger.info("Создаём проверяющую коллекцию автомобилей");
        List<Car> result = carService.getAvailableCars();
        verify(carsDao).getAvailableCars(); // <- если не вызвано, значит сервис не использует мок
        // Проверка размера возвращенного списка
        assertEquals(1, result.size());
        // Проверяем доступный автомобиль по статусу
        assertEquals(CarStatus.AVAILABLE_FOR_LEASING, result.get(0).getStatusAboutLeasing());
    }

    @Test
    public void DeleteCarFromBDTests() {
        CarsDao carsDao = new CarsDao(getConnection());
        logger.info("Если VIN авто существует, то в БД такой автомобиль удаляем");
        String vin = "JUF12345618QZ9B01";
        if (carsDao.findByVin(vin).isPresent()) {
            carsDao.deleteCarFromBD(vin);
        }
        logger.info("Создали авто");
        Car car1 = new Car(vin, "Volvo", "XC90", 2018, new BigDecimal("8700"));
        car1.setStatusAboutLeasing(CarStatus.AVAILABLE_FOR_LEASING);
        carsDao.addCar(car1);
        logger.info("Проверяем наличие созданного авто в БД");
        Car getCarByVin = carsDao.findByVin(car1.getVin()).orElseThrow();
        assertEquals(getCarByVin.getVin(), car1.getVin(), "VIN авто не совпадает");
        logger.info("Удаляем авто в БД");
        carsDao.deleteCarFromBD(getCarByVin.getVin());
        boolean noCar = carsDao.findByVin(car1.getVin()).isEmpty();
        logger.info("Проверяем, что автомобиль удалён");
        assertTrue(noCar, "Машина не удалилась из БД");
    }

    @Test
    public void ExistPassportOrPhoneTests() {

        CustomersDao customersDao = mock(CustomersDao.class);
        CustomerService customerService = new CustomerService(customersDao);
        String passport = "1234567890";
        // Создание тестового автомобиля
        logger.info("Создали первого клиента");
        Customer customer1 = new Customer("г г г", passport, "+79019019012");

        // мокируем DAO, а не сервис
        when(customersDao.findByPassportAndPhone(passport)).thenReturn(Optional.of(customer1));

        boolean exists = customerService.existPassportOrPhone(passport);
        assertTrue(exists, "Значение паспорт у клиента не указан");

        verify(customersDao).findByPassportAndPhone(passport); // <- если не вызвано, значит сервис не использует мок
        System.out.println(mockingDetails(customersDao).getInvocations());
    }

    @Test
    public void VinValidTest() {
        String vin = "JUF12345678QZ4BR9";
        logger.info("Проверяем валидность передаваемого параметра для VIN = {}", vin);
        assertTrue(vinValidation(vin), "Проверка не прошла, вводимый VIN не валиден");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ФАК12345678РС4ЖИ9", "+_)(*?:%;№", "null"})
    public void VinInvalidTest(String vin) {
        logger.info("Передаём невалидные данные для параметра VIN = {}", vin);
        assertFalse(vinValidation(vin), "Проверка прошла, вводимый VIN не валиден");
    }

    @Test
    public void ValidYearTests() {
        Integer year = 2005;
        logger.info("Проверяем валидность передаваемого параметра для года автомобиля = {}", year);
        assertTrue(yearValidation(year), "Проверка не прошла, вводимый Год не валиден");
    }

    @ParameterizedTest
    @ValueSource(ints = {1999, 2026, -1000})
    public void InvalidYearTests(Integer year) {
        logger.info("Передаём некорректные данные для года автомобиля = {}", year);
        assertFalse(yearValidation(year), "Проверка прошла, вводимый Год не валиден");
    }

    @Test
    public void ValidCustomerTest() {
        String name = "Валидный Валид Валидович";
        logger.info("Проверяем валидность передаваемого параметра для ФИО = {}", name);
        assertTrue(customerValidation(name), "Проверка не прошла, вводимое ФИО корректное");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "Ivanov", "Петров Фёдор"})
    public void InvalidCustomerTest(String name) {
        logger.info("Передаём некорректные данные передаваемого параметра для ФИО = {}", name);
        assertFalse(customerValidation(name), "Проверка не прошла, вводимое ФИО не корректное");
    }

}
