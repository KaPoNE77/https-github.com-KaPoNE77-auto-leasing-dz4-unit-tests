package ru.bell.ui;

import ru.bell.model.Car;
import ru.bell.model.Customer;
import ru.bell.model.LeasingContract;
import ru.bell.services.CarService;
import ru.bell.services.CustomerService;
import ru.bell.services.LeasingContractService;

import java.math.BigDecimal;
import java.util.Scanner;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;

/**
 * Консольное меню для работы с лизинговыми договорами.
 * <p>
 * Обеспечивает пользовательский интерфейс для:
 * <ul>
 *   <li>создания лизинговых договоров;</li>
 *   <li>просмотра активных договоров;</li>
 *   <li>получения истории договоров по клиенту.</li>
 * </ul>
 * Взаимодействует с сервисами автомобилей, клиентов
 * и лизинговых договоров.
 */
public class ContractMenu {

    /**
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Сервис для работы с автомобилями.
     */
    private final CarService carService;
    /**
     * Сервис для работы с клиентами.
     */
    private final CustomerService customerService;
    /**
     * Сервис для работы с лизинговыми договорами.
     */
    private final LeasingContractService leasingContractService;

    /**
     * Создаёт экземпляр меню договоров.
     *
     * @param carService              сервис автомобилей
     * @param customerService         сервис клиентов
     * @param leasingContractService  сервис лизинговых договоров
     */
    public ContractMenu(CarService carService,
                        CustomerService customerService,
                        LeasingContractService leasingContractService) {
        this.carService = carService;
        this.customerService = customerService;
        this.leasingContractService = leasingContractService;
    }

    /**
     * Выводит основное меню работы с договорами.
     */
    public void viewContractMenu() {
        System.out.println("""
                
                   === ДОГОВОРЫ ===
                1. Создать договор
                2. Активные договоры
                3. История по клиенту
                0. Назад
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
     * Метод ввода первоначального взноса за автомобиль при составлении договора
     * @return первоначальный взнос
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
     * Выводит справочное меню поиска клиента.
     * <p>
     * Метод не используется напрямую в текущей реализации,
     * служит подсказкой по допустимым форматам ввода.
     */
    public void viewSearchContractMenu() {
        System.out.println("""
                
                1. Для поиска по id -  введите номер id(111)
                2. Для поиска по ФИО - введите ФИО(Иванов Иван Иванович)
                3. Для поиска по телефону - введите номер телефона(+1234567890)
                0. Назад
                """);
    }

    /**
     * Запускает основной цикл меню договоров.
     * <p>
     * В зависимости от выбора пользователя:
     * <ul>
     *   <li>создаёт новый лизинговый договор;</li>
     *   <li>отображает информацию по активному договору;</li>
     *   <li>выводит историю договоров по клиенту.</li>
     * </ul>
     * Цикл завершается при выборе пункта «0».
     */
    public void contractMenu() {
        boolean runner = true;

        while (runner) {
            viewContractMenu();

            Integer choice = readInt();
            if (choice == null) {
                System.out.println("Введите число");
                continue;
            }

            switch (choice) {
                case 1:
                    if (!carService.isLoaded() || !customerService.isLoaded() || !leasingContractService.isLoaded()) {
                        System.out.println("Данные еще загружаются, пожалуйста, подождите...");
                        break;
                    }

                        Customer customer = null;
                        while (customer == null) {
                            System.out.println("Введите один из параметров: ФИО, номер телефона");
                            String paramContract = scanner.nextLine().trim();
                            if (paramContract.equals("0")) {
                                break; // отмена создания договора
                            }

                            customer = customerService.searchForLeasingContract(paramContract);
                        }
                        if (customer == null) {
                            break; // отменили
                        }

                        System.out.println("Выберите свободный автомобиль по VIN: ");
                        //carService.getAvailableCars().forEach(System.out::println);
                        carService.getAvailableCars().forEach(System.out::println);
                        String vinParam = scanner.nextLine().trim().toUpperCase();
                        System.out.println(vinParam);

                        System.out.println("Вводим срок договора, мес: ");
                        Integer duration = readInt();
                        if (duration == null) {
                            System.out.println("Некорректный срок");
                            break;
                        }

                        System.out.println("Введите первоначальный взнос по договору");
                        BigDecimal downPayment = readBigDecimal();
                        if (downPayment == null) {
                            System.out.println("Некорректная сумма");
                            break;
                        }

                        LeasingContract newContract = leasingContractService
                                .addLeasingContract(vinParam, downPayment, duration, customer);
                        if (newContract == null) break;

                        System.out.println("Договор создан");
                        System.out.println("Номер: " + newContract.getNumber());
                        System.out.println("График платежей (аннуитет): "
                                + leasingContractService.getFirstPayment(newContract));
                    break;
                case 2:
                    System.out.println("Введите номер договора");
                    String numberContract = scanner.nextLine().trim();
                    leasingContractService.getActivesContract(numberContract).forEach(System.out::println);
                    break;
                case 3:
                    System.out.println("Введите ФИО клиента: ");
                    String nameOfCustomer = scanner.nextLine().trim();
                    leasingContractService.getHistoryOfContractsForCustomer(nameOfCustomer)
                            .forEach(System.out::println);
                    break;
                case 0:
                    runner = false;
                    break;
                default:
                    System.out.println(NOT_FOUND_REPEAT);
            }
        }
    }
}
