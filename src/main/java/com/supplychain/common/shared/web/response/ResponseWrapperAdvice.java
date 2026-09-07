package com.supplychain.common.shared.web.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.supplychain.common.shared.web.ApiPath;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Wraps non-paginated 2xx API responses into {@link DataResponseDto},
 * complementing the paginated {@link PageResponseDto} shape. Skips:
 * <ul>
 *   <li>non-API paths (swagger, /health)</li>
 *   <li>already enveloped bodies ({@link ApiResponse}, {@link ErrorResponse})</li>
 *   <li>paginated bodies ({@link PageResponseDto})</li>
 *   <li>null bodies (e.g. {@code @ResponseStatus(NO_CONTENT)} void endpoints)</li>
 *   <li>binary/streaming bodies</li>
 * </ul>
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class ResponseWrapperAdvice implements ResponseBodyAdvice<Object> {

    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        if (!request.getURI().getPath().startsWith(ApiPath.API_V1)
                || body == null
                || body instanceof DataResponseDto
                || body instanceof ApiResponse
                || body instanceof ErrorResponse
                || body instanceof PageResponseDto
                || body instanceof byte[]
                || body instanceof org.springframework.core.io.Resource) {
            return body;
        }

        DataResponseDto<Object> wrapped = DataResponseDto.from(body);

        if (body instanceof String) {
            // StringHttpMessageConverter is selected for String bodies; it will only
            // write another String, so serialize the envelope ourselves.
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            try {
                return objectMapper.writeValueAsString(wrapped);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to serialize wrapped response", e);
            }
        }

        return wrapped;
    }
}
