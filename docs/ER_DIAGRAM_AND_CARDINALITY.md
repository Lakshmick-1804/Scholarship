# ER Diagram and Cardinality (`scholarship_finder_db`)

```mermaid
erDiagram
    users ||--o| student_profiles : "has (1:1)"
    users ||--o{ saved_scholarships : "saves (1:M)"
    scholarships ||--o{ saved_scholarships : "saved in (1:M)"
    scholarships ||--o{ scholarship_courses : "allows (1:M)"
    users ||--o{ password_resets : "requests (1:M)"
    users ||--o{ notifications : "receives (1:M)"
    scholarships ||--o{ notifications : "triggers (1:M)"
```

## Relationships & Cardinality
- **One-to-One (1:1)**: `users` → `student_profiles` (`UNIQUE (user_id)` with `ON DELETE CASCADE`). A user has at most one profile; each profile belongs to exactly one user.
- **One-to-Many (1:M)**: `users` → `notifications`, `users` → `password_resets`, `scholarships` → `scholarship_courses`, `scholarships` → `notifications`.
- **Many-to-Many (M:N)**: `users` ↔ `scholarships` resolved through the `saved_scholarships` junction table with `UNIQUE (user_id, scholarship_id)` to prevent duplicate saves.
- **Independent Audit Table**: `audit_logs` intentionally has no foreign key to `scholarships` so audit history survives `DELETE` operations.
