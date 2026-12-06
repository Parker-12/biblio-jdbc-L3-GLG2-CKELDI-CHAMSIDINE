package sn.isi.biblio.model;

public class Book
{

    private int id;
    private String isbn;
    private String title;
    private Integer publicationYear;   // nullable en base
    private String publisher;
    private Integer pageCount;         // nullable en base
    private int totalCopies;
    private int availableCopies;
    private int categoryId;
    private int authorId;

    // Remplis uniquement par la requête de détail (JOIN) : etape 3
    private String authorName;
    private String categoryLabel;

    public Book() {
    }

    /** Nouveau livre : tous les exemplaires sont disponibles. */
    public Book(String isbn, String title, Integer publicationYear, String publisher,
                Integer pageCount, int totalCopies, int categoryId, int authorId) {
        this.isbn = isbn;
        this.title = title;
        this.publicationYear = publicationYear;
        this.publisher = publisher;
        this.pageCount = pageCount;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
        this.categoryId = categoryId;
        this.authorId = authorId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public Integer getPageCount() {
        return pageCount;
    }

    public void setPageCount(Integer pageCount) {
        this.pageCount = pageCount;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public int getAuthorId() {
        return authorId;
    }

    public void setAuthorId(int authorId) {
        this.authorId = authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getCategoryLabel() {
        return categoryLabel;
    }

    public void setCategoryLabel(String categoryLabel) {
        this.categoryLabel = categoryLabel;
    }

    @Override
    public String toString() {
        return "Book{id=" + id + ", isbn='" + isbn + "', title='" + title + "', year=" + publicationYear
                + ", publisher='" + publisher + "', pages=" + pageCount
                + ", copies=" + availableCopies + "/" + totalCopies
                + ", categoryId=" + categoryId + ", authorId=" + authorId + "}";
    }
}
