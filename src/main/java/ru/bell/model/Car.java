package ru.bell.model;

import ru.bell.constant.CarStatus;
import java.math.BigDecimal;
import static java.lang.String.format;

/**
 * Модель автомобиля.
 *
 * <p>Содержит основную информацию об автомобиле, включая идентификатор VIN,
 * марку, модель, год выпуска, стоимость и текущий статус в системе лизинга.</p>
 */
public class Car {

    /**
     * Уникальный VIN-номер автомобиля.
     */
    private String vin;

    /**
     * Марка автомобиля.
     */
    private String brand;

    /**
     * Модель автомобиля.
     */
    private String model;

    /**
     * Год выпуска автомобиля.
     */
    private Integer year;

    /**
     * Стоимость автомобиля.
     */
    private BigDecimal price;

    /**
     * Текущий статус автомобиля в системе лизинга.
     */
    private CarStatus statusAboutLeasing;

    /**
     * Конструктор по умолчанию.
     */
    public Car() {
    }

    /**
     * Создаёт объект автомобиля с указанными параметрами.
     *
     * <p>Статус лизинга по умолчанию устанавливается как
     * {@link CarStatus#AVAILABLE_FOR_LEASING}.</p>
     *
     * @param vin   VIN-номер автомобиля
     * @param brand марка автомобиля
     * @param model модель автомобиля
     * @param year  год выпуска
     * @param price стоимость автомобиля
     */
    public Car(String vin, String brand, String model, Integer year, BigDecimal price) {
        this.vin = vin;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.price = price;
        this.statusAboutLeasing = CarStatus.AVAILABLE_FOR_LEASING;
    }

    /**
     * Возвращает VIN-номер автомобиля.
     *
     * @return the vin
     */
    public String getVin() {
        return vin;
    }

    /**
     * Устанавливает VIN-номер автомобиля.
     *
     * @param vin the vin
     */
    public void setVin(String vin) {
        this.vin = vin;
    }

    /**
     * Возвращает марку автомобиля.
     *
     * @return the brand
     */
    public String getBrand() {
        return brand;
    }

    /**
     * Устанавливает марку автомобиля.
     *
     * @param brand the brand
     */
    public void setBrand(String brand) {
        this.brand = brand;
    }

    /**
     * Возвращает модель автомобиля.
     *
     * @return the model
     */
    public String getModel() {
        return model;
    }

    /**
     * Устанавливает модель автомобиля.
     *
     * @param model the model
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * Возвращает год выпуска автомобиля.
     *
     * @return the year
     */
    public Integer getYear() {
        return year;
    }

    /**
     * Устанавливает год выпуска автомобиля.
     *
     * @param year the year
     */
    public void setYear(int year) {
        this.year = year;
    }

    /**
     * Возвращает стоимость автомобиля.
     *
     * @return the price
     */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * Устанавливает стоимость автомобиля.
     *
     * @param price the price
     */
    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    /**
     * Возвращает текущий статус автомобиля в системе лизинга.
     *
     * @return the status about leasing
     */
    public CarStatus getStatusAboutLeasing() {
        return statusAboutLeasing;
    }

    /**
     * Устанавливает статус автомобиля в системе лизинга.
     *
     * @param statusAboutLeasing the status about leasing
     */
    public void setStatusAboutLeasing(CarStatus statusAboutLeasing) {
        this.statusAboutLeasing = statusAboutLeasing;
    }

    /**
     * Возвращает строковое представление автомобиля.
     *
     * <p>Формат включает VIN, марку, модель, год выпуска, стоимость и текстовое
     * отображение статуса лизинга.</p>
     */
    @Override
    public String toString() {
        return format(
                "[VIN: %s] %s %s, %s г. — %s ₽ (%s)",
                vin,
                brand,
                model,
                year,
                price,
                statusAboutLeasing == CarStatus.AVAILABLE_FOR_LEASING
                        ? "доступен"
                        : "в лизинге"
        );
    }
}