CREATE TABLE product_categories (
    id BIGINT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

INSERT INTO product_categories
    (id, code, name)
VALUES
    (1, 'ELECTRONICS', 'Electronics'),
    (2, 'COMPUTERS_ACCESSORIES', 'Computer & Accessories'),
    (3, 'HOME_DECOR', 'Home & Decor'),
    (4, 'APPLIANCES', 'Appliances'),
    (5, 'SPORTS_OUTDOORS', 'Sports & Outdoors'),
    (6, 'FASHION_ACCESSORIES', 'Fashion & Accessories'),
    (7, 'AUTOMOTIVE', 'Automotive'),
    (8, 'OTHER', 'Other');