package com.dathihi.book.mapper;

import com.dathihi.book.dto.BookRequest;
import com.dathihi.book.dto.BookResponse;
import com.dathihi.book.entity.Book;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface BookMapper {
    BookResponse toResponse(Book book);
    Book toEntity(BookRequest request);
    void updateEntity(@MappingTarget Book book, BookRequest request);
}

