package ru.homeinventory.item;

public interface RetirementService {

    /**
     * Освобождает вещи, зависящие от устройства, которое выходит из эксплуатации
     * (поломка, списание или удаление). Выполняется в транзакции вызывающего кода.
     * <ul>
     *   <li>BUNDLE_ACCESSORY → SPARE, связь снимается, «осталось от» заполняется, место сохраняется;</li>
     *   <li>COMPATIBLE_PART в SPARE → попадает в результат для уведомления;</li>
     *   <li>привязка устройства к узлу питания снимается.</li>
     * </ul>
     * Статус самого устройства метод не меняет.
     */
    RetirementOutcome releaseDependents(Item device);
}
