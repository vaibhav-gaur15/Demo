package com.example.challenge.library;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LibraryServiceTest {

    private LibraryService library;

    @BeforeEach
    void setUp() {
        library = new LibraryService();
    }

    @Nested
    @DisplayName("addBook")
    class AddBookTests {

        @Test
        void addsBookSuccessfully() {
            Book book = library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");

            assertThat(book).isNotNull();
            assertThat(book.getIsbn()).isEqualTo("978-0-13-468599-1");
            assertThat(book.getTitle()).isEqualTo("Effective Java");
            assertThat(book.getAuthor()).isEqualTo("Joshua Bloch");
            assertThat(book.isAvailable()).isTrue();
        }

        @Test
        void throwsWhenIsbnAlreadyExists() {
            library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");

            assertThatThrownBy(() -> library.addBook("978-0-13-468599-1", "Another Book", "Author"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("already exists");
        }
    }

    @Nested
    @DisplayName("registerMember")
    class RegisterMemberTests {

        @Test
        void registersMemberSuccessfully() {
            Member member = library.registerMember("M001", "Alice Smith");

            assertThat(member).isNotNull();
            assertThat(member.getMemberId()).isEqualTo("M001");
            assertThat(member.getName()).isEqualTo("Alice Smith");
            assertThat(member.getBorrowedBooks()).isEmpty();
            assertThat(member.getFineBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        void throwsWhenMemberIdAlreadyExists() {
            library.registerMember("M001", "Alice Smith");

            assertThatThrownBy(() -> library.registerMember("M001", "Bob Jones"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("already registered");
        }
    }

    @Nested
    @DisplayName("checkoutBook")
    class CheckoutBookTests {

        @BeforeEach
        void addBooksAndMember() {
            library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");
            library.addBook("978-0-201-63361-0", "Design Patterns", "Gang of Four");
            library.addBook("978-1-61729-494-5", "Spring in Action", "Craig Walls");
            library.addBook("978-0-321-35668-0", "Clean Code", "Robert Martin");
            library.registerMember("M001", "Alice Smith");
        }

        @Test
        void checkoutSucceeds() {
            library.checkoutBook("M001", "978-0-13-468599-1");

            List<Book> borrowed = library.getMemberBorrowingHistory("M001");
            assertThat(borrowed).hasSize(1);
            assertThat(borrowed.get(0).getIsbn()).isEqualTo("978-0-13-468599-1");
            assertThat(library.getAvailableBooks()).hasSize(3);
        }

        @Test
        void blocksCheckoutWhenMaxBooksReached() {
            library.checkoutBook("M001", "978-0-13-468599-1");
            library.checkoutBook("M001", "978-0-201-63361-0");
            library.checkoutBook("M001", "978-1-61729-494-5");

            assertThatThrownBy(() -> library.checkoutBook("M001", "978-0-321-35668-0"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("max 3 books");
        }

        @Test
        void blocksCheckoutWhenBookNotAvailable() {
            library.registerMember("M002", "Bob Jones");
            library.checkoutBook("M001", "978-0-13-468599-1");

            assertThatThrownBy(() -> library.checkoutBook("M002", "978-0-13-468599-1"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("not available");
        }

        @Test
        void blocksCheckoutWhenFinesExceedTenDollars() {
            Member member = library.registerMember("M002", "Bob Jones");
            member.setFineBalance(new BigDecimal("10.01"));

            assertThatThrownBy(() -> library.checkoutBook("M002", "978-0-13-468599-1"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("outstanding fines");
        }

        @Test
        void allowsCheckoutWhenFinesExactlyTenDollars() {
            Member member = library.registerMember("M002", "Bob Jones");
            member.setFineBalance(new BigDecimal("10.00"));

            library.checkoutBook("M002", "978-0-13-468599-1");
            assertThat(library.getMemberBorrowingHistory("M002")).hasSize(1);
        }

        @Test
        void throwsWhenMemberNotFound() {
            assertThatThrownBy(() -> library.checkoutBook("M999", "978-0-13-468599-1"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("Member M999 not found");
        }

        @Test
        void throwsWhenBookNotFound() {
            assertThatThrownBy(() -> library.checkoutBook("M001", "999-0-00-000000-0"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("Book 999-0-00-000000-0 not found");
        }
    }

    @Nested
    @DisplayName("returnBook")
    class ReturnBookTests {

        @BeforeEach
        void setup() {
            library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");
            library.registerMember("M001", "Alice Smith");
            library.checkoutBook("M001", "978-0-13-468599-1");
        }

        @Test
        void returnOnTimeHasNoFine() {
            BigDecimal fine = library.returnBook("M001", "978-0-13-468599-1");

            assertThat(fine).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(library.getMemberBorrowingHistory("M001")).isEmpty();
            assertThat(library.getAvailableBooks()).hasSize(1);
        }

        @Test
        void throwsWhenMemberDidNotBorrowBook() {
            library.registerMember("M002", "Bob Jones");

            assertThatThrownBy(() -> library.returnBook("M002", "978-0-13-468599-1"))
                    .isInstanceOf(LibraryException.class)
                    .hasMessageContaining("did not borrow");
        }
    }

    @Nested
    @DisplayName("calculateFine")
    class CalculateFineTests {

        @Test
        void returnsZeroWhenReturnedOnTime() {
            LocalDate checkout = LocalDate.now().minusDays(7);
            LocalDate returnDate = LocalDate.now();

            BigDecimal fine = library.calculateFine(checkout, returnDate);

            assertThat(fine).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        void returnsZeroWhenReturnedWithin14Days() {
            LocalDate checkout = LocalDate.now().minusDays(10);
            LocalDate returnDate = LocalDate.now();

            BigDecimal fine = library.calculateFine(checkout, returnDate);

            assertThat(fine).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        void chargesFiftyCentsPerDayOverdue() {
            LocalDate checkout = LocalDate.now().minusDays(20);
            LocalDate returnDate = LocalDate.now();

            BigDecimal fine = library.calculateFine(checkout, returnDate);

            assertThat(fine).isEqualByComparingTo(new BigDecimal("3.00"));
        }

        @Test
        void usesBigDecimalPrecision() {
            LocalDate checkout = LocalDate.now().minusDays(15);
            LocalDate returnDate = LocalDate.now();

            BigDecimal fine = library.calculateFine(checkout, returnDate);

            assertThat(fine).isEqualByComparingTo(new BigDecimal("0.50"));
        }
    }

    @Nested
    @DisplayName("getAvailableBooks")
    class GetAvailableBooksTests {

        @Test
        void returnsEmptyWhenNoBooks() {
            assertThat(library.getAvailableBooks()).isEmpty();
        }

        @Test
        void returnsOnlyAvailableBooks() {
            library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");
            library.addBook("978-0-201-63361-0", "Design Patterns", "Gang of Four");
            library.registerMember("M001", "Alice Smith");
            library.checkoutBook("M001", "978-0-13-468599-1");

            List<Book> available = library.getAvailableBooks();

            assertThat(available).hasSize(1);
            assertThat(available.get(0).getIsbn()).isEqualTo("978-0-201-63361-0");
        }
    }

    @Nested
    @DisplayName("getMemberBorrowingHistory")
    class GetMemberBorrowingHistoryTests {

        @Test
        void returnsEmptyForUnknownMember() {
            assertThat(library.getMemberBorrowingHistory("M999")).isEmpty();
        }

        @Test
        void returnsCurrentBorrowedBooks() {
            library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");
            library.registerMember("M001", "Alice Smith");
            library.checkoutBook("M001", "978-0-13-468599-1");

            List<Book> history = library.getMemberBorrowingHistory("M001");

            assertThat(history).hasSize(1);
            assertThat(history.get(0).getTitle()).isEqualTo("Effective Java");
        }
    }
}
