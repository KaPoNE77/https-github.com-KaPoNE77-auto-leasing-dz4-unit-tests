package ru.bell.model;

import static java.lang.String.format;

/**
 * Модель клиента.
 *
 * <p>Содержит основные идентификационные и контактные данные клиента,
 * используемые при оформлении договоров и взаимодействии с системой.</p>
 */
public class Customer {

    /**
     * Уникальный идентификатор клиента.
     */
    private long id;

    /**
     * Полное имя клиента.
     */
    private String name;

    /**
     * Паспортные данные клиента.
     */
    private String passport;

    /**
     * Контактный номер телефона клиента.
     */
    private String phone;

    /**
     * Конструктор по умолчанию.
     */
    public Customer() {
    }

    /**
     * Создаёт объект клиента с указанными параметрами.
     *
     * //@param id       уникальный идентификатор клиента
     * @param name     имя клиента
     * @param passport паспортные данные
     * @param phone    номер телефона
     */
    public Customer(String name, String passport, String phone) {
        this.id = id;
        this.name = name;
        this.passport = passport;
        this.phone = phone;
    }


    /**
     * Возвращает идентификатор клиента.
     */
//    public int getId() {
//        return id;
//    }
    public long getId() {
        return id;
    }

    /**
     * Устанавливает id клиента
     * @param id {@code id-клиента}
     */
//    //public void setId(int id) {
//        this.id = id;
//    }
    public void setId(long id) {
        this.id = id;
    }

    /**
     * Возвращает имя клиента.
     */
    public String getName() {
        return name;
    }

    /**
     * Устанавливает имя клиента.
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Возвращает паспортные данные клиента.
     */
    public String getPassport() {
        return passport;
    }

    /**
     * Устанавливает паспортные данные клиента.
     */
    public void setPassport(String passport) {
        this.passport = passport;
    }

    /**
     * Возвращает номер телефона клиента.
     *
     * @return the phone
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Устанавливает номер телефона клиента.
     *
     * @param phone - номер телефона
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * Возвращает строковое представление клиента.
     *
     * <p>Формат включает идентификатор, имя, паспортные данные и телефон.</p>
     */
    @Override
    public String toString() {
        return format(
                "%d. %s, %s, %s. ",
                id,
                name,
                passport,
                phone);
    }
}