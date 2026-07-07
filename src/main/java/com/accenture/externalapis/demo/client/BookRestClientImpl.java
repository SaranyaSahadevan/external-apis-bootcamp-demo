package com.accenture.externalapis.demo.client;

import com.accenture.externalapis.demo.config.ExternalServiceProperties;
import com.accenture.externalapis.demo.dto.BookApiResponse;
import com.accenture.externalapis.demo.dto.BookDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

@Component
public class BookRestClientImpl implements BookRestClient {

    private final RestClient restClient;

    public BookRestClientImpl(RestClient.Builder builder,
                              ExternalServiceProperties properties) {

        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .build();
    }

    @Override
    public BookDto getBook(Long id) {

        try {

            BookApiResponse response = restClient.get()
                    .uri("/books/{id}", id)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError,
                            (request, response1) -> {
                                throw new ClientException("Book not found or client error.");
                            })
                    .onStatus(HttpStatusCode::is5xxServerError,
                            (request, response1) -> {
                                throw new ClientException("External service returned server error.");
                            })
                    .body(BookApiResponse.class);

            if (response == null) {
                throw new ClientException("Book not found.");
            }

            return mapToDto(response);

        } catch (ResourceAccessException ex) {
            throw new ClientException("Unable to connect to external service.", ex);
        }
    }

    @Override
    public List<BookDto> getAllBooks() {

        try {

            BookApiResponse[] response = restClient.get()
                    .uri("/books")
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError,
                            (request, response1) -> {
                                throw new ClientException("Client error while fetching books.");
                            })
                    .onStatus(HttpStatusCode::is5xxServerError,
                            (request, response1) -> {
                                throw new ClientException("Server error while fetching books.");
                            })
                    .body(BookApiResponse[].class);

            if (response == null) {
                return List.of();
            }

            return Arrays.stream(response)
                    .map(this::mapToDto)
                    .toList();

        } catch (ResourceAccessException ex) {
            throw new ClientException("Unable to connect to external service.", ex);
        }
    }

    private BookDto mapToDto(BookApiResponse book) {
        return new BookDto(
                book.title(),
                book.author(),
                book.genre(),
                book.price()
        );
    }
}