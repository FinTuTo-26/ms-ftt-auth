package com.fintuto.auth.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HttpGlobalResponseDTO<T> {

    private boolean success;
    private String message;
    private T data;
    private Instant timestamp;

    public static <T> HttpGlobalResponseDTO<T> ok(String message, T data) {
        return HttpGlobalResponseDTO.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> HttpGlobalResponseDTO<T> error(String message) {
        return HttpGlobalResponseDTO.<T>builder()
                .success(false)
                .message(message)
                .data(null)
                .timestamp(Instant.now())
                .build();
    }
}
