# BusinessPlatform

This repository contains the code for the Business Platform project.

Before submitting significant changes, please consider the following:
- Is the code well documented?
- Have you tested the code?
- Have you ensured that the code is working?
- Have you verified that the code does not break anything?

Test units have yet to be written.

Code merged to the `main` branch will not go to production.

## Todo:
- [ ] Write test units
- [ ] Finish API endpoints (Menu, Restaurant)
- ...

## Database Design

Data should be referenced and not stored in a single table.

### Bad Practice:
```sql
CREATE TABLE `restaurant` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL,
  `address` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `menu` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### Good Practice:
```sql
CREATE TABLE `location` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `address` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `latitude` varchar(255) NOT NULL,
  `longitude` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `menu` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `restaurant_id` int(11) NOT NULL,
  `name` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  FOREIGN KEY (`restaurant_id`) REFERENCES `restaurant`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `menu_item` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `menu_id` int(11) NOT NULL,
  `name` varchar(255) NOT NULL,
  `price` INT(11) NOT NULL,
  `image` varchar(255) NOT NULL,
  `description` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  FOREIGN KEY (`menu_id`) REFERENCES `menu`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

# Menu [Drinks] -> Menu Item [Coke, Pepsi, Sprite]
# Menu [Food] -> Menu Item [Burger, Pizza, Fries]

CREATE TABLE `restaurant` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL,
  `location_id` int(11) NOT NULL,
  `owner_uuid` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  FOREIGN KEY (`location_id`) REFERENCES `location`(`id`),         
  FOREIGN KEY (`owner_uuid`) REFERENCES `users`(`uuid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

# This is just a simple example.
```

By chunking the data, it becomes more organized, easier to manage, and more marketable.

## Request for Comment:
How should we deploy software updates to production?