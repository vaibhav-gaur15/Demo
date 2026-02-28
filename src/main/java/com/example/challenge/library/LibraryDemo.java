package com.example.challenge.library;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class LibraryDemo {

    public static void main(String[] args) {
        LibraryService library = new LibraryService();

        // Add books
        library.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch");
        library.addBook("978-0-201-63361-0", "Design Patterns", "Gang of Four");
        library.addBook("978-1-61729-494-5", "Spring in Action", "Craig Walls");
        library.addBook("978-0-321-35668-0", "Clean Code", "Robert Martin");

        // Register members
        library.registerMember("M001", "Alice Smith");
        library.registerMember("M002", "Bob Jones");

        // Demonstrate getAvailableBooks
        List<Book> available = library.getAvailableBooks();
        System.out.println("Available books: " + available.size());

        // Checkout books
        library.checkoutBook("M001", "978-0-13-468599-1");
        library.checkoutBook("M001", "978-0-201-63361-0");
        library.checkoutBook("M001", "978-1-61729-494-5");

        // Demonstrate max 3 books - this would throw if we tried a 4th
        System.out.println("Member M001 borrowed: " + library.getMemberBorrowingHistory("M001").size());

        // Return one book (on time - no fine)
        BigDecimal fine = library.returnBook("M001", "978-0-13-468599-1");
        System.out.println("Fine for on-time return: $" + fine);

        // Demonstrate overdue fine calculation
        BigDecimal overdueFine = library.calculateFine(
                LocalDate.now().minusDays(20),
                LocalDate.now());
        System.out.println("Fine for 6 days overdue: $" + overdueFine);

        // Final available books
        System.out.println("Available after returns: " + library.getAvailableBooks().size());
    }
}
