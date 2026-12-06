package ru.homeinventory;

import org.junit.jupiter.api.Test;
import ru.homeinventory.common.ApiError;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiErrorTest {
    @Test
    void buildsError() {
        ApiError e = ApiError.of(404, "Not Found", "нет такой комнаты");
        assertEquals(404, e.status());
        assertEquals("нет такой комнаты", e.message());
    }
}
