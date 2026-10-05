-- The original check constraint predates the current ItemCategory enum.
-- Run this migration once against the existing PostgreSQL/Supabase database.
ALTER TABLE item DROP CONSTRAINT IF EXISTS item_category_check;

ALTER TABLE item
    ADD CONSTRAINT item_category_check
    CHECK (category IN (
        'ELECTRONICS',
        'DOCUMENTS',
        'ACCESSORIES',
        'BAGS',
        'CLOTHES',
        'ANIMALS',
        'KEYS',
        'OTHER',
        'OTHERS',
        'DOCUMENTO'
    ));
