package com.dathihi.book.mapper;

import com.dathihi.book.dto.BookRequest;
import com.dathihi.book.dto.BookResponse;
import com.dathihi.book.entity.Book;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2025-12-02T09:52:10+0700",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.44.0.v20251118-1623, environment: Java 21.0.9 (Eclipse Adoptium)"
)
@Component
public class BookMapperImpl implements BookMapper {

    @Override
    public BookResponse toResponse(Book book) {
        if ( book == null ) {
            return null;
        }

        BookResponse.BookResponseBuilder bookResponse = BookResponse.builder();

        bookResponse.author( book.getAuthor() );
        bookResponse.chapterCount( book.getChapterCount() );
        bookResponse.coverImage( book.getCoverImage() );
        bookResponse.createdAt( book.getCreatedAt() );
        bookResponse.description( book.getDescription() );
        bookResponse.featured( book.getFeatured() );
        Set<String> set = book.getGenres();
        if ( set != null ) {
            bookResponse.genres( new LinkedHashSet<String>( set ) );
        }
        bookResponse.id( book.getId() );
        bookResponse.rating( book.getRating() );
        bookResponse.ratingCount( book.getRatingCount() );
        bookResponse.status( book.getStatus() );
        bookResponse.title( book.getTitle() );
        bookResponse.updatedAt( book.getUpdatedAt() );
        bookResponse.viewCount( book.getViewCount() );

        return bookResponse.build();
    }

    @Override
    public Book toEntity(BookRequest request) {
        if ( request == null ) {
            return null;
        }

        Book.BookBuilder book = Book.builder();

        book.author( request.getAuthor() );
        book.coverImage( request.getCoverImage() );
        book.description( request.getDescription() );
        book.featured( request.getFeatured() );
        Set<String> set = request.getGenres();
        if ( set != null ) {
            book.genres( new LinkedHashSet<String>( set ) );
        }
        book.status( request.getStatus() );
        book.title( request.getTitle() );

        return book.build();
    }

    @Override
    public void updateEntity(Book book, BookRequest request) {
        if ( request == null ) {
            return;
        }

        if ( request.getAuthor() != null ) {
            book.setAuthor( request.getAuthor() );
        }
        if ( request.getCoverImage() != null ) {
            book.setCoverImage( request.getCoverImage() );
        }
        if ( request.getDescription() != null ) {
            book.setDescription( request.getDescription() );
        }
        if ( request.getFeatured() != null ) {
            book.setFeatured( request.getFeatured() );
        }
        if ( book.getGenres() != null ) {
            Set<String> set = request.getGenres();
            if ( set != null ) {
                book.getGenres().clear();
                book.getGenres().addAll( set );
            }
        }
        else {
            Set<String> set = request.getGenres();
            if ( set != null ) {
                book.setGenres( new LinkedHashSet<String>( set ) );
            }
        }
        if ( request.getStatus() != null ) {
            book.setStatus( request.getStatus() );
        }
        if ( request.getTitle() != null ) {
            book.setTitle( request.getTitle() );
        }
    }
}
