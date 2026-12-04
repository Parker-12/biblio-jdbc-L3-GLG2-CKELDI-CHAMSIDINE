-- =====================================================================
-- BiblioJDBCL3 - Schéma MySQL 8
-- =====================================================================

DROP TABLE IF EXISTS loan;
DROP TABLE IF EXISTS book;
DROP TABLE IF EXISTS student;
DROP TABLE IF EXISTS author;
DROP TABLE IF EXISTS category;

CREATE TABLE category (
                          id    INT AUTO_INCREMENT PRIMARY KEY,
                          label VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE author (
                        id          INT AUTO_INCREMENT PRIMARY KEY,
                        last_name   VARCHAR(100) NOT NULL,
                        first_name  VARCHAR(100),
                        nationality VARCHAR(60)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE book (
                      id               INT AUTO_INCREMENT PRIMARY KEY,
                      isbn             VARCHAR(17)  NOT NULL UNIQUE,
                      title            VARCHAR(255) NOT NULL,
                      publication_year INT,
                      publisher        VARCHAR(150),
                      page_count       INT CHECK (page_count > 0),
                      total_copies     INT NOT NULL CHECK (total_copies >= 0),
                      available_copies INT NOT NULL,
                      category_id      INT NOT NULL,
                      author_id        INT NOT NULL,
                      CHECK (available_copies BETWEEN 0 AND total_copies),
                      FOREIGN KEY (category_id) REFERENCES category(id),
                      FOREIGN KEY (author_id)   REFERENCES author(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE student (
                         id             INT AUTO_INCREMENT PRIMARY KEY,
                         student_number VARCHAR(20)  NOT NULL UNIQUE,
                         last_name      VARCHAR(100) NOT NULL,
                         first_name     VARCHAR(100) NOT NULL,
                         email          VARCHAR(150) NOT NULL UNIQUE,
                         program        VARCHAR(100),
                         level          VARCHAR(2) CHECK (level IN ('L1','L2','L3','M1','M2'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE loan (
                      id          INT AUTO_INCREMENT PRIMARY KEY,
                      student_id  INT  NOT NULL,
                      book_id     INT  NOT NULL,
                      loan_date   DATE NOT NULL DEFAULT (CURRENT_DATE),
                      due_date    DATE NOT NULL,
                      return_date DATE,
                      penalty     INT DEFAULT 0,
                      FOREIGN KEY (student_id) REFERENCES student(id),
                      FOREIGN KEY (book_id)    REFERENCES book(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
