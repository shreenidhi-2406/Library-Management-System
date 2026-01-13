package main;
import java.util.Scanner;
import java.sql.*;

class Book {
    int id;
    String title;
    String author;
    int quantity;
    Book next;

    public Book(int id, String title, String author, int quantity) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.quantity = quantity;
        this.next = null;
    }
}

class DeletedBookStack {
    Book[] stack = new Book[100];
    int top = -1;

    public void push(Book b) {
        if (top == 99) {
            System.out.println("Stack full!");
            return;
        }
        stack[++top] = b;
    }

    public Book pop() {
        if (top == -1) {
            System.out.println("Nothing to undo!");
            return null;
        }
        return stack[top--];
    }
}

class Library {
    private Book head;
    DeletedBookStack deletedStack = new DeletedBookStack();

    public void addBook(int id, String title, String author, int quantity) {
        Book newBook = new Book(id, title, author, quantity);
        if (head == null)
            head = newBook;
        else {
            Book temp = head;
            while (temp.next != null)
                temp.next = newBook;
        }

        try (Connection con = DBConnection.getConnection()) {
            String check = "SELECT * FROM books WHERE id = ?";
            PreparedStatement psCheck = con.prepareStatement(check);
            psCheck.setInt(1, id);
            ResultSet rs = psCheck.executeQuery();

            if (rs.next()) {
                String update = "UPDATE books SET quantity = quantity + ? WHERE id = ?";
                PreparedStatement psUpdate = con.prepareStatement(update);
                psUpdate.setInt(1, quantity);
                psUpdate.setInt(2, id);
                psUpdate.executeUpdate();
                System.out.println("Book quantity updated successfully!");
            } else {
                String insert = "INSERT INTO books (id, title, author, quantity) VALUES (?, ?, ?, ?)";
                PreparedStatement psInsert = con.prepareStatement(insert);
                psInsert.setInt(1, id);
                psInsert.setString(2, title);
                psInsert.setString(3, author);
                psInsert.setInt(4, quantity);
                psInsert.executeUpdate();
                System.out.println("New book added successfully!");
            }

        } catch (SQLException e) {
            System.out.println("Error adding book: " + e.getMessage());
        }
    }

    public void deleteBook(int id) {
        try (Connection con = DBConnection.getConnection()) {
            String check = "SELECT * FROM books WHERE id = ?";
            PreparedStatement ps1 = con.prepareStatement(check);
            ps1.setInt(1, id);
            ResultSet rs = ps1.executeQuery();

            if (!rs.next()) {
                System.out.println("Book not found!");
                return;
            }

            int qty = rs.getInt("quantity");
            String title = rs.getString("title");
            String author = rs.getString("author");

            if (qty > 1) {
                String update = "UPDATE books SET quantity = quantity - 1 WHERE id = ?";
                PreparedStatement ps2 = con.prepareStatement(update);
                ps2.setInt(1, id);
                ps2.executeUpdate();
                System.out.println("One copy removed successfully!");
            } else {
                deletedStack.push(new Book(id, title, author, qty));
                String delete = "DELETE FROM books WHERE id = ?";
                PreparedStatement ps3 = con.prepareStatement(delete);
                ps3.setInt(1, id);
                ps3.executeUpdate();
                System.out.println("Last copy removed; book deleted completely!");
            }
        } catch (SQLException e) {
            System.out.println("Error deleting book: " + e.getMessage());
        }
    }

    public void displayBooks() {
        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT * FROM books";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(q);
            boolean found = false;

            System.out.println("\n--- Library Books ---");
            System.out.printf("%-5s %-25s %-25s %-15s%n", "ID", "Title", "Author", "Quantity");
            System.out.println("-----------------------------------------------------------------------");

            while (rs.next()) {
                found = true;
                System.out.printf("%-5d %-25s %-25s %-15d%n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getInt("quantity"));
            }
            if (!found)
                System.out.println("No books in library.");
        } catch (SQLException e) {
            System.out.println("Error displaying books: " + e.getMessage());
        }
    }

    public void viewBorrowedBooks() {
        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT * FROM bookings";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(q);
            boolean found = false;

            System.out.println("\n--- Borrowed Books ---");
            System.out.printf("%-5s %-15s %-15s %-25s %-15s %-10s%n",
                    "ID", "Username", "Phone", "Book Title", "Booking Date", "Days");
            System.out.println("-------------------------------------------------------------------------------");

            while (rs.next()) {
                found = true;
                System.out.printf("%-5d %-15s %-15s %-25s %-15s %-10d%n",
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("phone"),
                        rs.getString("book_title"),
                        rs.getDate("booking_date"),
                        rs.getInt("days"));
            }

            if (!found)
                System.out.println("No borrowed books found.");

        } catch (SQLException e) {
            System.out.println("Error fetching borrowed books: " + e.getMessage());
        }
    }

    public void searchBook(String query) {
        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT * FROM books WHERE id = ? OR title = ?";
            PreparedStatement ps = con.prepareStatement(q);
            try {
                ps.setInt(1, Integer.parseInt(query));
            } catch (NumberFormatException e) {
                ps.setInt(1, -1);
            }
            ps.setString(2, query);
            ResultSet rs = ps.executeQuery();
            boolean found = false;

            System.out.println("\n--- Search Results ---");
            System.out.printf("%-5s %-25s %-25s %-15s%n", "ID", "Title", "Author", "Quantity");
            System.out.println("-----------------------------------------------------------------------");

            while (rs.next()) {
                found = true;
                System.out.printf("%-5d %-25s %-25s %-15d%n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getInt("quantity"));
            }

            if (!found)
                System.out.println("No book found!");
        } catch (SQLException e) {
            System.out.println("Error searching: " + e.getMessage());
        }
    }

    public void undoDelete() {
        Book b = deletedStack.pop();
        if (b != null) {
            addBook(b.id, b.title, b.author, b.quantity);
            System.out.println("Undo successful! Book restored.");
        }
    }
}

public class LibraryAdminMain {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Library lib = new Library();
        int choice;

        do {
            System.out.println("\n--- Library Admin Menu ---");
            System.out.println("1. Add Book");
            System.out.println("2. Delete Book");
            System.out.println("3. Display Books");
            System.out.println("4. View Borrowed Books");
            System.out.println("5. Undo Delete");
            System.out.println("6. Search Book");
            System.out.println("7. Exit");
            System.out.print("Enter your choice: ");
            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1 -> {
                    System.out.print("Enter ID: ");
                    int id = sc.nextInt();
                    sc.nextLine();
                    System.out.print("Enter Title: ");
                    String title = sc.nextLine();
                    System.out.print("Enter Author: ");
                    String author = sc.nextLine();
                    System.out.print("Enter Quantity: ");
                    int quantity = sc.nextInt();
                    lib.addBook(id, title, author, quantity);
                }
                case 2 -> {
                    System.out.print("Enter ID to delete: ");
                    int delId = sc.nextInt();
                    lib.deleteBook(delId);
                }
                case 3 -> lib.displayBooks();
                case 4 -> lib.viewBorrowedBooks();
                case 5 -> lib.undoDelete();
                case 6 -> {
                    System.out.print("Enter Book ID or Title to search: ");
                    String query = sc.nextLine();
                    lib.searchBook(query);
                }
                case 7 -> System.out.println("Exiting...");
                default -> System.out.println("Invalid choice!");
            }
        } while (choice != 7);
    }
}
