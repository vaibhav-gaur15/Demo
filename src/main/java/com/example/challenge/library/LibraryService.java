package com.example.challenge.library;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LibraryService {

    private static final int MAX_BOOKS_PER_MEMBER = 3;
    private static final int CHECKOUT_DAYS = 14;
    private static final BigDecimal FINE_PER_DAY = new BigDecimal("0.50");
    private static final BigDecimal MAX_FINE_BEFORE_BLOCK = new BigDecimal("10.00");

    private final Map<String, Book> books = new HashMap<>();
    private final Map<String, Member> members = new HashMap<>();
    private final Map<String, Map<String, LocalDate>> memberCheckoutDates = new HashMap<>();

    public Book addBook(String isbn, String title, String author) {
        if (books.containsKey(isbn)) {
            throw new LibraryException("Book with ISBN " + isbn + " already exists");
        }
        Book book = Book.builder()
                .isbn(isbn)
                .title(title)
                .author(author)
                .isAvailable(true)
                .build();
        books.put(isbn, book);
        log.info("Added book: {} - {}", isbn, title);
        return book;
    }

    public Member registerMember(String memberId, String name) {
        if (members.containsKey(memberId)) {
            throw new LibraryException("Member " + memberId + " already registered");
        }
        Member member = Member.builder()
                .memberId(memberId)
                .name(name)
                .borrowedBooks(new ArrayList<>())
                .fineBalance(BigDecimal.ZERO)
                .build();
        members.put(memberId, member);
        memberCheckoutDates.put(memberId, new HashMap<>());
        log.info("Registered member: {} - {}", memberId, name);
        return member;
    }

    public void checkoutBook(String memberId, String isbn) {
        Member member = getMemberOrThrow(memberId);
        Book book = getBookOrThrow(isbn);

        if (!book.isAvailable()) {
            throw new LibraryException("Book " + isbn + " is not available");
        }
        if (member.getFineBalance().compareTo(MAX_FINE_BEFORE_BLOCK) > 0) {
            throw new LibraryException("Checkout blocked: member has outstanding fines of $" + member.getFineBalance());
        }
        if (member.getBorrowedBooks().size() >= MAX_BOOKS_PER_MEMBER) {
            throw new LibraryException("Member has reached max " + MAX_BOOKS_PER_MEMBER + " books");
        }

        book.setAvailable(false);
        member.getBorrowedBooks().add(book);
        memberCheckoutDates.get(memberId).put(isbn, LocalDate.now());
        log.info("Checked out book {} for member {}", isbn, memberId);
    }

    public BigDecimal returnBook(String memberId, String isbn) {
        Member member = getMemberOrThrow(memberId);
        Book book = getBookOrThrow(isbn);

        if (!member.getBorrowedBooks().contains(book)) {
            throw new LibraryException("Member " + memberId + " did not borrow book " + isbn);
        }

        LocalDate checkoutDate = memberCheckoutDates.get(memberId).get(isbn);
        BigDecimal fine = calculateFine(checkoutDate, LocalDate.now());

        member.getBorrowedBooks().remove(book);
        memberCheckoutDates.get(memberId).remove(isbn);
        book.setAvailable(true);
        member.setFineBalance(member.getFineBalance().add(fine));

        log.info("Returned book {} for member {}, fine: ${}", isbn, memberId, fine);
        return fine;
    }

    public BigDecimal calculateFine(LocalDate checkoutDate, LocalDate returnDate) {
        if (returnDate == null) {
            returnDate = LocalDate.now();
        }
        if (!returnDate.isAfter(checkoutDate.plusDays(CHECKOUT_DAYS))) {
            return BigDecimal.ZERO;
        }
        long overdueDays = java.time.temporal.ChronoUnit.DAYS.between(
                checkoutDate.plusDays(CHECKOUT_DAYS), returnDate);
        return FINE_PER_DAY.multiply(BigDecimal.valueOf(overdueDays)).setScale(2, RoundingMode.HALF_UP);
    }

    public List<Book> getAvailableBooks() {
        return books.values().stream()
                .filter(Book::isAvailable)
                .toList();
    }

    public List<Book> getMemberBorrowingHistory(String memberId) {
        Member member = members.get(memberId);
        if (member == null) {
            return Collections.emptyList();
        }
        return new ArrayList<>(member.getBorrowedBooks());
    }

    private Member getMemberOrThrow(String memberId) {
        return Optional.ofNullable(members.get(memberId))
                .orElseThrow(() -> new LibraryException("Member " + memberId + " not found"));
    }

    private Book getBookOrThrow(String isbn) {
        return Optional.ofNullable(books.get(isbn))
                .orElseThrow(() -> new LibraryException("Book " + isbn + " not found"));
    }
}
