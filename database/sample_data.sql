-- Run after schema.sql. Checked against the providers' own pages in December 2026.
-- Unverified values are NULL and shown as "Unavailable" on the website.
USE scholarship_finder_db;

INSERT IGNORE INTO scholarships
 (name, provider, description, amount, amount_note, education_level, min_year, max_year,
  min_class12_pct, min_class12_year, max_family_income, requires_indian_citizen,
  requires_regular_fulltime, other_criteria, criteria_complete, deadline,
  application_url, source_url, verified_on)
VALUES
 ('Reliance Foundation Undergraduate Scholarship', 'Reliance Foundation',
  'Merit-cum-means scholarship for first-year students in regular full-time undergraduate degrees of any stream (2026-27 cycle).',
  200000, 'Up to Rs 2 lakh over the whole degree', 'UNDERGRADUATE', 1, 1,
  60, NULL, 1500000, TRUE, TRUE,
  'The online aptitude test is mandatory. Diploma-only applicants and two-year or six-year programmes are not eligible. Preference for household income below Rs 2.5 lakh.',
  TRUE, '2026-10-05',
  'https://www.scholarships.reliancefoundation.org/UG_Scholarship',
  'https://www.scholarships.reliancefoundation.org/assets/pdf/UG_FAQ.pdf', '2026-12-17'),
 ('FFE Scholarship (Engineering, Medicine and Law)', 'Foundation For Excellence',
  'Scholarship for first-year B.E./B.Tech, integrated M.Tech, MBBS and LLB students, based on academic performance and family income.',
  NULL, 'Amount not stated on the official page', 'UNDERGRADUATE', 1, 1,
  NULL, 2025, 399999, FALSE, FALSE,
  'Entrance-exam rank cut-offs apply and differ by exam, state and institute type. Family income must be below Rs 4 lakh. Check the official page.',
  FALSE, NULL,
  'https://ffe.org/scholarships/', 'https://ffe.org/scholarships/', '2026-12-17');

INSERT IGNORE INTO scholarship_courses (scholarship_id, course)
SELECT id, c.course FROM scholarships
JOIN (SELECT 'B.E./B.Tech' AS course UNION ALL SELECT 'Integrated M.Tech (5-year)'
      UNION ALL SELECT 'MBBS' UNION ALL SELECT 'LLB') c
WHERE provider = 'Foundation For Excellence';

SELECT * FROM scholarships;
