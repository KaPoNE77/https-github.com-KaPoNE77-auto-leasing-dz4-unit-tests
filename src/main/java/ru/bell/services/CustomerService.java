package ru.bell.services;

import ru.bell.dao.CustomersDao;
import ru.bell.model.Customer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import static ru.bell.config.AsyncExecutor.submitIO;
import static ru.bell.config.AsyncExecutor.submitIo;
import static ru.bell.db.ConnectionManager.getConnection;
import static ru.bell.validate.InputValidation.*;
import static ru.bell.util.JsonFileUtils.readJsonArray;

/**
 * Сервис для работы с клиентами.
 * <p>
 * Отвечает за:
 * <ul>
 *   <li>загрузку списка клиентов из JSON-файла;</li>
 *   <li>добавление новых клиентов;</li>
 *   <li>поиск клиентов по различным параметрам;</li>
 *   <li>предоставление доступа к списку клиентов.</li>
 * </ul>
 */
public class CustomerService {

    //private final CopyOnWriteArrayList<Customer> customers = new CopyOnWriteArrayList<>();
    private final AtomicBoolean loaded = new AtomicBoolean(false);

    private final CustomersDao customersDao;

    /**
     * Путь к JSON-файлу, содержащему список клиентов.
     */
    private final String path_to_customer_file = "src/main/customer.json";


    /**
     * Прод-конструктор
     */
    public CustomerService() {
        this(new CustomersDao(getConnection()), true);
    }

    /**
     * Конструктор для тестов/DI
     * @param customersDao
     */
    public CustomerService(CustomersDao customersDao) {
        this(customersDao, false);
    }

    /**
     * Создаёт экземпляр сервиса клиентов.
     * <p>
     * При инициализации загружает список клиентов
     * из JSON-файла.
     */
    public CustomerService(CustomersDao customersDao, boolean startLoader) {
        this.customersDao = customersDao;
        if (startLoader) {
            startLoaderThreadCustomer();
        } else {
            loaded.set(true);// чтобы ensureLoadedOrMessage не мешал в тестах
        }
    }

    /**
     * Приватный метод для многопоточки
     */
    private void startLoaderThreadCustomer() {
        Thread loader = new Thread(() -> {
            try {
//            List<Customer> data = readJsonArray(path_to_customer_file, Customer.class);
//            customers.addAll(data);
            } finally {
                loaded.set(true);
            }
        }, "customer-loader");
        loader.start();
//        customers = readJsonArray(path_to_customer_file, Customer.class);
    }

    public boolean isLoaded() {
        return loaded.get();
    }

    private boolean ensureLoadedOrMessage() {
        if (!isLoaded()) {
            System.out.println("Данные ещё загружаются, пожалуйста, подождите...");
            return false;
        }
        return true;
    }

    /**
     * Добавляет нового клиента и сохраняет изменения в файл.
     *
     * @param name     ФИО клиента
     * @param passport номер паспорта
     * @param phone    номер телефона
     * @return добавленный объект {@link Customer}
     */
    public Customer addCustomer(String name, String passport, String phone) {
        if (!ensureLoadedOrMessage()) return null;

        if (name == null || name.isBlank()) {
            System.out.println("ФИО введено некорректно");
            return null;
        }
        if (!passportValidation(passport)) {
            System.out.println("Номер паспорта введён некорректно");
            return null;
        }
        if (!phoneValidation(phone)) {
            System.out.println("Номер телефона введён некорректно");
            return null;
        }
        if(existPassportOrPhone(passport)) {
            System.out.println("Номер паспорта не уникален");
            return null;
        }
        if (existPassportOrPhone(phone)) {
            System.out.println("Номер телефона не уникален");
            return null;
        }

        Customer newCustomer = new Customer(name, passport, phone);
        Future<Customer> future = saveCustomer(newCustomer);
        Customer saved;
        try {
             saved = future.get();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }

        return saved;
    }

    /**
     * Метод для проверки наличия паспорта или телефона
     * @param value - параметр паспорта или телефона
     * @return {@code Boolean}
     */
    public boolean existPassportOrPhone(String value) {
        return customersDao.findByPassportAndPhone(value).isPresent();
    }

    /**
     * Возвращает список всех клиентов.
     * <p>
     * Возвращаемый список является неизменяемой копией
     * внутренней коллекции.
     *
     * @return неизменяемый список клиентов
     */
    public List<Customer> viewCustomers() {
        if (!ensureLoadedOrMessage()) return List.of();
        return List.copyOf(customersDao.showAllCustomers());
    }

    /**
     * Выполняет поиск клиента для оформления лизингового договора.
     * <p>
     * Поиск выполняется в следующем порядке:
     * <ol>
     *   <li>по идентификатору клиента;</li>
     *   <li>по ФИО клиента;</li>
     *   <li>по номеру телефона.</li>
     * </ol>
     * Тип поиска определяется результатами валидации входной строки.
     *
     * @param parameter строковый параметр поиска
     * @return найденный клиент либо {@code null}, если клиент не найден
     * или ввод некорректен
     */
    public Customer searchForLeasingContract(String parameter) {
        if (!ensureLoadedOrMessage()) return null;

        if (idValidation(parameter)) {
            return findCustomer(parameter, "Клиент с таким ID не найден");
        }

        if (phoneValidation(parameter) || passportValidation(parameter)) {
            return findCustomer(parameter, "Клиент с таким телефоном или паспортом не найден");
        }

        // Проверяем однофамильцев
        if (customerValidation(parameter)) {
            List<Customer> sameName = customersDao.findByFio(parameter);

            if (sameName.size() == 1) {
                return sameName.getFirst();
            }

            if (sameName.size() == 0) {
                 System.out.println("Клиент с таким ФИО не найден");
                 return null;
            }

            // выводим сообщение, что есть однофамильцы и просим уточнение телефона
            System.out.println("Найдено несколько клиентов с таким ФИО. Уточните по телефону: ");
            sameName.forEach(System.out::println);
            return null;
        }

        System.out.println("Некорректный ввод");
        return null;
    }

    /**
     * Поиск клиента по заданному параметру
     * @param value {@code значение поиска}
     * @param notFoundMessage {@code сообщение}
     * @return {@link Customer}
     */
    private Customer findCustomer(String value, String notFoundMessage) {
        Optional<Customer> customerOpt = customersDao.findByPassportAndPhone(value);

        if (customerOpt.isEmpty()) {
            System.out.println(notFoundMessage);
            return null;
        }
        return customerOpt.get();
    }

    /**
     * Выполняет расширенный поиск клиентов по имени и/или паспорту.
     * <p>
     * Входная строка может содержать:
     * <ul>
     *   <li>части имени клиента (в произвольном порядке);</li>
     *   <li>номер паспорта, состоящий только из цифр.</li>
     * </ul>
     * Поиск по имени выполняется без учёта регистра.
     *
     * @param input строка параметров поиска
     * @return список клиентов, удовлетворяющих условиям поиска
     */
    public List<Customer> searchCustomer(String input) {
        if (!ensureLoadedOrMessage()) return List.of();
        if (input == null || input.isBlank()) return List.of();

        String[] parts = input.trim().split("\\s+");
        String phone = null;
        List<String> nameParts = new ArrayList<>();

        for (String part : parts) {
            if (part.matches("\\d+")) {
                phone = part;
            } else {
                nameParts.add(part.toLowerCase());
            }
        }

        return phone != null ? List.of(customersDao.findByPassportAndPhone(input).get())
                : customersDao.findByFio(input);
    }

    public Future<Customer> saveCustomer(Customer customer) {
        return submitIO(() -> customersDao.addCustomer(customer));
    }
}
