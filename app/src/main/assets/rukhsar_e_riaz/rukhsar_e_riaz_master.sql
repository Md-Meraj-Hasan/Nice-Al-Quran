PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS books (
    book_id INTEGER PRIMARY KEY AUTOINCREMENT,
    title_roman TEXT NOT NULL,
    title_urdu TEXT,
    title_english TEXT,
    author TEXT NOT NULL,
    dedicated_to TEXT,
    publication_year INTEGER,
    genre TEXT,
    description TEXT
);

CREATE TABLE IF NOT EXISTS kalaam (
    kalaam_id INTEGER PRIMARY KEY AUTOINCREMENT,
    book_id INTEGER NOT NULL,
    title_roman TEXT NOT NULL,
    title_urdu TEXT,
    form_type TEXT DEFAULT 'Qasida',
    language TEXT DEFAULT 'Urdu',
    FOREIGN KEY (book_id) REFERENCES books(book_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS ashaar (
    ashaar_id INTEGER PRIMARY KEY AUTOINCREMENT,
    kalaam_id INTEGER NOT NULL,
    couplet_number INTEGER NOT NULL,
    roman_urdu TEXT NOT NULL,
    urdu_script TEXT,
    FOREIGN KEY (kalaam_id) REFERENCES kalaam(kalaam_id) ON DELETE CASCADE
);

INSERT OR IGNORE INTO books (
    book_id, title_roman, title_urdu, title_english,
    author, dedicated_to, publication_year, genre, description
) VALUES (
    1,
    'Rukhsar-e-Riaz',
    'رخسارِ ریاض',
    'The Face of Riaz',
    'Younus AlGohar',
    'Riaz Ahmed Gohar Shahi',
    2003,
    'Sufi Poetry / Qasida / Manqabat',
    'Collection of Urdu spiritual poetry and Qasaid written by Sayyidi Younus AlGohar in devotion to Sayedna Riaz Ahmed Gohar Shahi.'
);