-- Index facultatifs (optimisation) : accélèrent les jointures et les contrôles d'emprunt.
-- À ajouter à la fin de schema-postgres.sql (MySQL/InnoDB indexe déjà les clés étrangères).
CREATE INDEX idx_book_category ON book(category_id);
CREATE INDEX idx_book_author   ON book(author_id);
CREATE INDEX idx_loan_student  ON loan(student_id);
CREATE INDEX idx_loan_book     ON loan(book_id);
-- Index partiel : uniquement les emprunts en cours (return_date IS NULL)
CREATE INDEX idx_loan_open     ON loan(due_date) WHERE return_date IS NULL;
