package unit;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.bell.ui.CarMenu;


import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.bell.validate.InputValidation.*;

/**
 * Тестовый класс
 */
class UnitTests {

    private static final Logger logger = LoggerFactory.getLogger(UnitTests.class);

    @ParameterizedTest
    @ValueSource(strings = {"JUF12345678QZ4BR9", "ФАК12345678РС4ЖИ9", "+_)(*?:%;№", "null"} )
    public void assertVinTest(String vin){
        logger.info("Проверяем валидность передаваемого параметра для VIN = {}", vin);
        assertTrue(vinValidation(vin), "Проверка не прошла, вводимый VIN не валиден");
    }

    @ParameterizedTest
    @ValueSource(ints = {1999, 2000, 2010, 2025, 2026, -1000} )
    public void assertYearTests(Integer year){
        logger.info("Проверяем валидность передаваемого параметра для года автомобиля = {}", year);
        assertTrue(yearValidation(year), "Проверка не прошла, вводимый СТАТУС не валиден");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "Ivanov", "Петров Фёдор", "Валидный Валид Валидович"} )
    public void assertCustomerTest(String name){
        logger.info("Проверяем валидность передаваемого параметра для ФИО = {}", name);
        assertTrue(customerValidation(name), "Проверка не прошла, вводимое ФИО не корректное");
    }


}
