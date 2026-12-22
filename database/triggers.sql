-- Run after schema.sql in MySQL Workbench.
-- Logs every INSERT, UPDATE and DELETE on scholarships into audit_logs.
USE scholarship_finder_db;

DROP TRIGGER IF EXISTS trg_scholarships_insert;
DROP TRIGGER IF EXISTS trg_scholarships_update;
DROP TRIGGER IF EXISTS trg_scholarships_delete;

DELIMITER $$
CREATE TRIGGER trg_scholarships_insert AFTER INSERT ON scholarships FOR EACH ROW
BEGIN
  INSERT INTO audit_logs (table_name, record_id, action, actor_user_id, new_values)
  VALUES ('scholarships', NEW.id, 'INSERT', @actor_user_id,
    JSON_OBJECT('name', NEW.name, 'provider', NEW.provider, 'amount', NEW.amount,
                'deadline', NEW.deadline, 'application_url', NEW.application_url));
END$$

CREATE TRIGGER trg_scholarships_update AFTER UPDATE ON scholarships FOR EACH ROW
BEGIN
  INSERT INTO audit_logs (table_name, record_id, action, actor_user_id, old_values, new_values)
  VALUES ('scholarships', NEW.id, 'UPDATE', @actor_user_id,
    JSON_OBJECT('name', OLD.name, 'provider', OLD.provider, 'amount', OLD.amount,
                'deadline', OLD.deadline, 'application_url', OLD.application_url),
    JSON_OBJECT('name', NEW.name, 'provider', NEW.provider, 'amount', NEW.amount,
                'deadline', NEW.deadline, 'application_url', NEW.application_url));
END$$

CREATE TRIGGER trg_scholarships_delete AFTER DELETE ON scholarships FOR EACH ROW
BEGIN
  INSERT INTO audit_logs (table_name, record_id, action, actor_user_id, old_values)
  VALUES ('scholarships', OLD.id, 'DELETE', @actor_user_id,
    JSON_OBJECT('name', OLD.name, 'provider', OLD.provider, 'amount', OLD.amount,
                'deadline', OLD.deadline, 'application_url', OLD.application_url));
END$$
DELIMITER ;
