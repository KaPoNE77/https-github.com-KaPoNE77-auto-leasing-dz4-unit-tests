package ru.bell.ui;

import ru.bell.services.CarService;
import ru.bell.services.CustomerService;
import ru.bell.services.LeasingContractService;

import java.util.Scanner;

import static ru.bell.config.AsyncExecutor.shutdown;
import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;

/**
 * Главное консольное меню приложения автолизинга.
 * <p>
 * Является точкой входа в пользовательский интерфейс и
 * предоставляет доступ ко всем основным разделам системы:
 * <ul>
 *   <li>управление автомобилями;</li>
 *   <li>управление клиентами;</li>
 *   <li>управление лизинговыми договорами;</li>
 *   <li>управление платежами.</li>
 * </ul>
 * <p>
 * Класс самостоятельно создаёт экземпляры сервисов
 * и запускает основной цикл меню.
 */
public class GeneralMenu {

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
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Создаёт экземпляр главного меню приложения.
     * <p>
     * В процессе:
     * <ul>
     *   <li>инициализируются все необходимые сервисы;</li>
     *   <li>запускается основной цикл пользовательского меню.</li>
     * </ul>
     */
    public GeneralMenu() {
        this.carService = new CarService();
        this.customerService = new CustomerService();
        this.leasingContractService = new LeasingContractService(carService);
        autoLeasingMenu();
    }

    /**
     * Выводит главное меню приложения.
     */
    public void menuMessage() {
        System.out.println("""
                
                   === АВТОЛИЗИНГ ===
                1. Управление автомобилями
                2. Управление клиентами
                3. Управление договорами
                4. Управление платежами
                0. Выход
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
     * Запускает основной цикл работы приложения.
     * <p>
     * В зависимости от выбора пользователя
     * осуществляется переход в соответствующее подменю.
     * Работа приложения завершается при выборе пункта «0».
     */
    public void autoLeasingMenu() {
        boolean running = true;

        while (running) {
            menuMessage();
            Integer choice = readInt();

//            int choice = scanner.nextInt();
//            scanner.nextLine();
            if (choice == null) {
                System.out.println("Введите число");
                continue;
            }

            switch (choice) {
                case 1:
                    new CarMenu(carService).carMenu();
                    break;
                case 2:
                    new CustomerMenu(customerService).customerMenu();
                    break;
                   case 3:
                    new ContractMenu(carService,customerService,leasingContractService).contractMenu();
                    break;
                case 4:
                    new PaymentMenu(leasingContractService).paymentMenu();
                    break;
                case 0:
                    System.out.println("Выходим из приложения.");
                    shutdown();
                    System.exit(0);
                    break;
                default:
                    System.out.println(NOT_FOUND_REPEAT);
            }
        }
    }
}

