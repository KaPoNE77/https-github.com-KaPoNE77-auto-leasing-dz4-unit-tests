package ru.bell.ui;

import ru.bell.model.Payment;
import ru.bell.services.LeasingContractService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.Future;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;
import static ru.bell.util.FormatUtils.formatRubleWithCents;

/**
 * Консольное меню для работы с платежами по лизинговым договорам.
 * <p>
 * Обеспечивает пользовательский интерфейс для:
 * <ul>
 *   <li>регистрации очередного платежа по договору;</li>
 *   <li>просмотра истории платежей по договору.</li>
 * </ul>
 * Взаимодействие с бизнес-логикой осуществляется
 * через {@link LeasingContractService}.
 */
public class PaymentMenu {

    /**
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Сервис для работы с лизинговыми договорами и платежами.
     */
    private final LeasingContractService leasingContractService;

    /**
     * Создаёт экземпляр меню платежей.
     *
     * @param leasingContractService сервис лизинговых договоров
     */
    public PaymentMenu(LeasingContractService leasingContractService) {
        this.leasingContractService = leasingContractService;
    }

    /**
     * Выводит текст меню работы с платежами.
     */
    public void viewPaymentMenu() {
        System.out.println("""
                
                   === ПЛАТЕЖИ ===
                1. Зарегистрировать платеж
                2. История по договору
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

    private BigDecimal readBigDecimal() {
        String raw = scanner.nextLine();
        if (raw == null) return null;

        raw = raw.trim();

        // убираем все пробелы (включая неразрывные)
        raw = raw.replaceAll("\\s+", "");
        raw = raw.replace("\u00A0", ""); // NBSP
        raw = raw.replace("\u202F", ""); // узкий NBSP

        raw = raw.replace(",", ".");

        // убираем знак валюты и прочие буквы
        raw = raw.replace("₽", "").replace("р", "").replace("руб", "");

        // пустая строка после чистки
        if (raw.isBlank()) return null;

        try {
            return new BigDecimal(raw);
        } catch (Exception e) {
            return null;
        }
    }

    public void paymentMenu() {
        boolean runner = true;

        while (runner) {
            viewPaymentMenu();

            Integer choice = readInt();
            if (choice == null) {
                System.out.println("Введите число");
                continue;
            }

            switch (choice) {
                case 1:
                    registerPayment();
                    break;
                case 2:
                    showHistory();
                    break;
                case 0:
                    runner = false;
                    break;
                default:
                    System.out.println(NOT_FOUND_REPEAT);
            }
        }
    }

    /**
     * Регистрация платежа.
     * <p>
     * ВАЖНО: меню не меняет статусы и не пишет в файл.
     * Оно только запускает фоновую обработку в сервисе.
     */
    private void registerPayment() {
        if (!leasingContractService.isLoaded()) {
            System.out.println("Данные еще загружаются, пожалуйста, подождите...");
            return;
        }

        System.out.println("Введите номер договора: ");
        String contractNumber = scanner.nextLine().trim();
        if (contractNumber.isBlank()) {
            System.out.println("Некорректный номер договора");
            return;
        }

        boolean closed = leasingContractService.checkContractStatus(contractNumber);
        if (!leasingContractService.hasSelectedContract()) {
            viewPaymentMenu();
            return;
        }
        if (closed) {
            System.out.println("Все платежи выполнены. Договор закрыт.");
            return;
        }

        Payment next = leasingContractService.peekNextPayment();
        if (next == null) {
            System.out.println("Нет неоплаченных платежей");
            return;
        }

        System.out.printf("Текущий платёж: %s (месяц %s)%n", formatRubleWithCents(next.getAmount()),
                next.getPaymentNumber());

        System.out.println("Введите сумму: ");
        BigDecimal input = readBigDecimal();
        if (input == null || input.signum() < 0 || next.getAmount().compareTo(input) != 0) {
            System.out.println("Платёж НЕ зачислен: неверная сумма");
            //viewPaymentMenu();
            return;
        }

        // в фоне проверяем сумму, меняем статус платежа, закрываем договор при последнем платеже, возврат авто в AVAILABLE, также сохраняем в фоне
        System.out.println("Платёж обрабатывается...");

        try {
            Future<String> f = leasingContractService.processPaymentAsync(contractNumber, input);
            String result = f.get();
            System.out.println(result);
        } catch (Exception e) {
            System.out.println("Ошибка обработки платежа: " + e.getMessage());
        }
    }

    /**
     * Просмотр истории договора по номеру договора
     */
    private void showHistory() {
        if (!leasingContractService.isLoaded()) {
            System.out.println("Данные еще загружаются, пожалуйста, подождите...");
            return;
        }

        System.out.println("Введите номер договора: ");
        String contractViewed = scanner.nextLine().trim();
        if (contractViewed.isBlank()) {
            System.out.println("Некорректный номер договора");
            return;
        }

        List<Payment> payments = leasingContractService.getPaymentsByContractNumber(contractViewed);
        if (payments == null || payments.isEmpty()) {
            System.out.println("Платежи не найдены или договор не найден");
            return;
        }

        leasingContractService.getPaymentInfoLines(payments).forEach(System.out::println);
    }
}
