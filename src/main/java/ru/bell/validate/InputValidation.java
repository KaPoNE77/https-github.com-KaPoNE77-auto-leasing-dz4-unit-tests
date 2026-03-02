package ru.bell.validate;

import java.time.Year;

/**
 * Утилитный класс для валидации пользовательского ввода.
 * <p>
 * Содержит набор статических методов для проверки корректности
 * строковых и числовых данных, используемых в приложении
 * автолизинга.
 * <p>
 * Класс не хранит состояние и предназначен исключительно
 * для проверки входных параметров.
 */
public class InputValidation {

    /**
     * Проверяет корректность VIN-номера.
     * <p>
     * VIN считается корректным, если:
     * <ul>
     *   <li>не равен {@code null};</li>
     *   <li>состоит ровно из 17 символов;</li>
     *   <li>содержит только заглавные латинские буквы и цифры.</li>
     * </ul>
     *
     * @param vin VIN-номер автомобиля
     * @return {@code true}, если VIN корректен, иначе {@code false}
     */
    public static boolean vinValidation(String vin) {
        return vin != null && vin.matches("^[A-Z0-9]{17}$");
    }

    /**
     * Проверяет корректность года выпуска автомобиля.
     * <p>
     * Год считается корректным, если:
     * <ul>
     *   <li>не равен {@code null};</li>
     *   <li>состоит из четырёх цифр;</li>
     *   <li>находится в диапазоне от 2000 до 2025 включительно.</li>
     * </ul>
     *
     * @param year год выпуска
     * @return {@code true}, если год корректен, иначе {@code false}
     */
    public static boolean yearValidation(Integer year) {
        if (year == null) return false;
        int current = Year.now().getValue()-1;
        String s = year.toString();
        //return s.matches("\\d{4}") && year >= 2000 && year <= 2025;
        return year >= 2000 && year <= current;
    }

    /**
     * Проверяет корректность ввода ФИО клиента.
     * <p>
     * ФИО считается корректным, если:
     * <ul>
     *   <li>не равно {@code null};</li>
     *   <li>состоит из трёх слов;</li>
     *   <li>каждое слово содержит только кириллические буквы;</li>
     *   <li>между словами используется один или несколько пробелов.</li>
     * </ul>
     *
     * @param customer строка с ФИО клиента
     * @return {@code true}, если ФИО корректно, иначе {@code false}
     */
    public static boolean customerValidation(String customer) {
        if (customer == null) {
            System.out.println("ФИО не может быть пустым");
            return false;
        }

        String value = customer.trim();

        // Проверка на латинские символы
        if (value.matches(".*[A-Za-z].*")) {
            System.out.println("Ввод английских символов запрещён. Используйте кириллицу");
            return false;
        }

        // Проверяем формат ФИО (3 слова на кириллице)
        if (!value.matches("^[А-Яа-яЁё]+\\s+[А-Яа-яЁё]+\\s+[А-Яа-яЁё]+$")) {
            System.out.println("ФИО должно состоять из трёх слов на кириллице (Фамилия Имя Отчество");
            return false;
        }
        return true;
    }

    /**
     * Проверяет корректность номера паспорта.
     * <p>
     * Паспорт считается корректным, если:
     * <ul>
     *   <li>не равен {@code null};</li>
     *   <li>состоит ровно из 10 цифр.</li>
     * </ul>
     *
     * @param passport номер паспорта
     * @return {@code true}, если номер паспорта корректен,
     * иначе {@code false}
     */
    public static boolean passportValidation (String passport) {
        return passport != null && passport.matches("\\d{10}");
    }

    /**
     * Проверяет корректность номера телефона.
     * <p>
     * Номер телефона считается корректным, если:
     * <ul>
     *   <li>не равен {@code null};</li>
     *   <li>начинается с символа {@code +};</li>
     *   <li>содержит ровно 11 цифр после символа {@code +}.</li>
     * </ul>
     *
     * @param phone номер телефона
     * @return {@code true}, если номер телефона корректен,
     * иначе {@code false}
     */
    public static boolean phoneValidation (String phone) {
        return phone != null && phone.matches("\\+\\d{11}");
    }

    /**
     * Проверяет корректность идентификатора.
     * <p>
     * Идентификатор считается корректным, если:
     * <ul>
     *   <li>не равен {@code null};</li>
     *   <li>является положительным целым числом;</li>
     *   <li>не начинается с нуля.</li>
     * </ul>
     *
     * @param id строковое представление идентификатора
     * @return {@code true}, если идентификатор корректен,
     * иначе {@code false}
     */
    public static boolean idValidation (String id) {
        return id != null && id.matches("[1-9]\\d*");
    }
}
