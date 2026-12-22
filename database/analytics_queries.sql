-- The website runs exactly these queries (the build copies this file into the app).
-- Each query is preceded by a marker line: query key, title, concepts.
USE scholarship_finder_db;

-- @query totals | Overview | COUNT(), scalar subqueries
SELECT (SELECT COUNT(*) FROM users WHERE role = 'STUDENT') AS students,
       (SELECT COUNT(*) FROM scholarships) AS scholarships,
       (SELECT COUNT(*) FROM saved_scholarships) AS saved;

-- @query amounts | Scholarship amounts (unknown amounts are ignored) | COUNT(), SUM(), AVG(), MIN(), MAX()
SELECT COUNT(amount) AS with_known_amount, SUM(amount) AS total_amount,
       ROUND(AVG(amount), 2) AS average_amount, MIN(amount) AS lowest_amount,
       MAX(amount) AS highest_amount
FROM scholarships;

-- @query by_provider | Scholarships by provider | GROUP BY, ORDER BY
SELECT provider, COUNT(*) AS total
FROM scholarships
GROUP BY provider
ORDER BY total DESC, provider;

-- @query multi_provider | Providers with two or more scholarships | GROUP BY, HAVING
SELECT provider, COUNT(*) AS total
FROM scholarships
GROUP BY provider
HAVING COUNT(*) >= 2
ORDER BY total DESC, provider;

-- @query by_level | Scholarships by education level | GROUP BY
SELECT education_level, COUNT(*) AS total
FROM scholarships
GROUP BY education_level
ORDER BY total DESC;

-- @query most_saved | Most saved scholarships | INNER JOIN, GROUP BY, ORDER BY
SELECT s.name, COUNT(ss.id) AS saves
FROM scholarships s
INNER JOIN saved_scholarships ss ON ss.scholarship_id = s.id
GROUP BY s.id, s.name
ORDER BY saves DESC, s.name
LIMIT 5;

-- @query save_counts | Saves for every scholarship, including zero | LEFT JOIN
SELECT s.name, COUNT(ss.id) AS saves
FROM scholarships s
LEFT JOIN saved_scholarships ss ON ss.scholarship_id = s.id
GROUP BY s.id, s.name
ORDER BY saves DESC, s.name;

-- @query above_average | Scholarships with above-average amount | Subquery, AVG()
SELECT name, amount
FROM scholarships
WHERE amount > (SELECT AVG(amount) FROM scholarships)
ORDER BY amount DESC;

-- @query unsaved_scholarships | Scholarships with no saves yet | Subquery, NOT EXISTS
SELECT s.name, s.provider
FROM scholarships s
WHERE NOT EXISTS (
  SELECT 1 FROM saved_scholarships ss WHERE ss.scholarship_id = s.id
)
ORDER BY s.name;
