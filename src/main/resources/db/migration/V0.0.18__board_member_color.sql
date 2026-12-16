-- Colore della board scelto da ciascun membro (solo per se'), dalla palette di Tailwind; NULL = nessun colore.
ALTER TABLE board_member ADD COLUMN color VARCHAR(10)
    CHECK (color IN ('red', 'orange', 'amber', 'yellow', 'lime', 'green', 'emerald', 'teal', 'cyan', 'sky', 'blue',
                     'indigo', 'violet', 'purple', 'fuchsia', 'pink', 'rose'));
