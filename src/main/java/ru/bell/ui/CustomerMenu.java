package ru.bell.ui;

import ru.bell.model.Customer;
import ru.bell.services.CustomerService;

import java.util.List;
import java.util.Scanner;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;
import static ru.bell.validate.InputValidation.*;

/**
 * Консольное меню для работы с клиентами.
 * <p>
 * Обеспечивает пользовательский интерфейс для:
 * <ul>
 *   <li>добавления новых клиентов;</li>
 *   <li>просмотра списка клиентов;</li>
 *   <li>поиска клиентов по ФИО и/или паспорту.</li>
 * </ul>
 * Взаимодействует с данными через {@link CustomerService}.
 */
public class CustomerMenu {

    /**
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Сервис для работы с клиентами.
     */
    private final CustomerService customerService;

    /**
     * Создаёт экземпляр меню клиентов.
     *
     * @param customerService сервис клиентов
     */
    public CustomerMenu(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * Выводит текст меню для работы с клиентами.
     */
    public void viewCustomerMenu() {
        System.out.println("""
                
                   === КЛИЕНТЫ ===
                1. Добавить клиента
                2. Список клиентов
                3. Поиск по ФИО/паспорту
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
     * Запускает основной цикл меню клиентов.
     * <p>
     * В зависимости от выбора пользователя:
     * <ul>
     *   <li>выполняется добавление нового клиента;</li>
     *   <li>отображается список всех клиентов;</li>
     *   <li>выполняется поиск клиентов по параметрам.</li>
     * </ul>
     * Цикл завершается при выборе пункта «0».
     */
    public void customerMenu() {
        boolean running = true;

        while (running) {
            viewCustomerMenu();
            Integer choice = readInt();

//            int choice = scanner.nextInt();
//            scanner.nextLine();

            if (choice == null) {
                System.out.println("Введите число");
                continue;
            }

            switch (choice) {
                case 1:
                    contextForAddCustomer();
                    break;
                case 2:
                    List<Customer> viewed = customerService.viewCustomers();
                    viewed.forEach(System.out::println);
                    break;
                case 3:
                    System.out.println("Введите один из параметров: ФИО, паспорт");
                    String param = scanner.nextLine();
                    List<Customer> searched = customerService.searchCustomer(param);
                    if (searched.isEmpty()) {
                        System.out.println("Клиент не найден");
                    } else {
                        searched.forEach(System.out::println);
                    }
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
     * Контекст добавления нового клиента.
     * <p>
     * Запрашивает у пользователя данные клиента,
     * выполняет валидацию паспорта и телефона,
     * проверяет их уникальность и при успешной проверке
     * добавляет клиента через {@link CustomerService}.
     * <p>
     * При некорректном вводе или нарушении уникальности
     * метод вызывает сам себя повторно.
     */
    public void contextForAddCustomer() {
        if (!customerService.isLoaded()) {
            System.out.println("Данные ещё загружаются, пожалуйста подождите...");
            return;
        }

        while (true) {
            System.out.println("\\n=== Добавление нового клиента ===");

            System.out.println("ФИО: ");
            String name = scanner.nextLine().trim();
            if (!customerValidation(name)) {
                contextForAddCustomer();
                return;
            }
            if (name.isBlank()) {
                System.out.println("ФИО введено некорректно");
                continue;
            }

            System.out.println("Паспорт: ");
            String passport = scanner.nextLine().trim();
            if (!passportValidation(passport)) {
                System.out.println("Номер паспорта введён не корректно");
                continue;
            }

            System.out.println("Телефон: ");
            String phone = scanner.nextLine().trim();
            if (!phoneValidation(phone)) {
                System.out.println("Номер телефона введён не корректно");
                continue;
            }
            if (customerService.existsPhone(phone)) {
                System.out.println("Номер телефона не уникален");
                continue;
            }

            Customer customer = customerService.addCustomer(name, passport, phone);
            if (customer == null) return;

            System.out.printf("Клиент добавлен! (ID: %d)%n", customer.getId());
            return;
        }

//        System.out.println("\n=== Добавление нового клиента ===");
//
//        System.out.println("ФИО: ");
//        String name = scanner.nextLine().trim();
//
//        System.out.println("Паспорт: ");
//        String passport = scanner.nextLine().trim();
//
//        if (!passportValidation(passport)) {
//            System.out.println("Номер паспорта введён не корректно");
//            contextForAddCustomer();
//            return;
//        }
//        boolean passportExists = customerService.getCustomers().stream()
//                .anyMatch(customer -> customer.getPassport().equals(passport));
//        if (passportExists) {
//            System.out.println("Номер паспорта не уникален");
//            contextForAddCustomer();
//            return;
//        }
//
//        System.out.println("Телефон: ");
//        String phone = scanner.nextLine().trim();
//
//        if (!phoneValidation(phone)) {
//            System.out.println("Номер телефона введён не корректно");
//            contextForAddCustomer();
//            return;
//        }
//        boolean phoneExists = customerService.getCustomers().stream()
//                .anyMatch(customer -> customer.getPhone().equals(phone));
//        if (phoneExists) {
//            System.out.println("Номер телефона не уникален");
//            contextForAddCustomer();
//            return;
//        }
//        Customer customer = customerService.addCustomer(name, passport, phone);
//        System.out.printf("Клиент добавлен! (ID: %d)", customer.getId());
    }
}
