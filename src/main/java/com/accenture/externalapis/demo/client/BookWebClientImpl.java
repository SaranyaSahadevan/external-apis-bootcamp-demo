package com.accenture.externalapis.demo.client;

import com.accenture.externalapis.demo.config.ExternalServiceProperties;
import com.accenture.externalapis.demo.dto.BookApiResponse;
import com.accenture.externalapis.demo.dto.BookDto;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Component
public class BookWebClientImpl implements BookWebClient {

    private final WebClient webClient;

    public BookWebClientImpl(WebClient.Builder builder,
                             ExternalServiceProperties properties) {

        this.webClient = builder
                .baseUrl(properties.baseUrl())
                .build();
    }

    @Override
    public Mono<BookDto> getBookAsync(Long id) {

        return webClient.get()
                .uri("/books/{id}", id)
                .retrieve()
                .bodyToMono(BookApiResponse.class)
                .timeout(Duration.ofSeconds(5))
                .retry(3)
                .map(this::mapToDto)
                .onErrorResume(WebClientResponseException.class,
                        ex -> Mono.error(new ClientException("External service error.", ex)))
                .onErrorResume(WebClientRequestException.class,
                        ex -> Mono.just(
                                new BookDto(
                                        "Unavailable",
                                        "Unknown",
                                        "Unknown",
                                        0.0
                                )
                        ));
    }

    @Override
    public Flux<BookDto> getAllBooksAsync() {

        return webClient.get()
                .uri("/books")
                .retrieve()
                .bodyToFlux(BookApiResponse.class)
                .timeout(Duration.ofSeconds(5))
                .retry(3)
                .map(this::mapToDto)
                .onErrorResume(WebClientResponseException.class,
                        ex -> Flux.error(new ClientException("External service error.", ex)))
                .onErrorResume(WebClientRequestException.class,
                        ex -> Flux.empty());
    }

    @Override
    public Mono<List<BookDto>> getBooksInParallel(Long id1, Long id2) {

        Mono<BookDto> first = getBookAsync(id1);
        Mono<BookDto> second = getBookAsync(id2);

        return Mono.zip(first, second)
                .map(tuple -> List.of(tuple.getT1(), tuple.getT2()));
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