package ru.homeinventory.search;

public interface SearchService {

    /**
     * Сквозной поиск по названию, бренду, модели, заметкам, магазину, комнате, месту хранения
     * (с учётом вложенности) и характеристикам specs, а также по самим местам хранения.
     */
    SearchResult search(String query, boolean includeArchived);
}
