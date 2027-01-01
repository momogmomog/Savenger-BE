-- Remove any invalid null rows
DELETE
FROM budgets_participants
WHERE user_id IS NULL
   OR budget_id IS NULL;

-- Safely deduplicate budgets_participants without a primary key
CREATE TEMPORARY TABLE tmp_budgets_participants AS
SELECT DISTINCT user_id, budget_id
FROM budgets_participants;

DELETE
FROM budgets_participants;

INSERT INTO budgets_participants (user_id, budget_id)
SELECT user_id, budget_id
FROM tmp_budgets_participants;

DROP TEMPORARY TABLE tmp_budgets_participants;

-- Enforce NOT NULL and unique (budget_id, user_id)
ALTER TABLE budgets_participants
    MODIFY COLUMN user_id bigint NOT NULL,
    MODIFY COLUMN budget_id bigint NOT NULL;

ALTER TABLE budgets_participants
    ADD CONSTRAINT UK_Budgets_Participants_Budget_User UNIQUE (budget_id, user_id);

CREATE TABLE budget_participant_permissions
(
    id         bigint auto_increment primary key,
    budget_id  bigint      NOT NULL,
    user_id    bigint      NOT NULL,
    permission varchar(64) NOT NULL,
    CONSTRAINT UK_Budget_Participant_Permission UNIQUE (budget_id, user_id, permission),
    CONSTRAINT FK_BPP_Budget FOREIGN KEY (budget_id) REFERENCES budgets (id) ON DELETE CASCADE,
    CONSTRAINT FK_BPP_User FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE budget_participant_allowed_categories
(
    id          bigint auto_increment primary key,
    budget_id   bigint NOT NULL,
    user_id     bigint NOT NULL,
    category_id bigint NOT NULL,
    CONSTRAINT UK_Budget_Participant_Category UNIQUE (budget_id, user_id, category_id),
    CONSTRAINT FK_BPAC_Budget FOREIGN KEY (budget_id) REFERENCES budgets (id) ON DELETE CASCADE,
    CONSTRAINT FK_BPAC_User FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT FK_BPAC_Category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE CASCADE
);

-- Migrate existing participants to read-only (VIEW_BUDGET) by default
INSERT INTO budget_participant_permissions (budget_id, user_id, permission)
SELECT DISTINCT budget_id, user_id, 'VIEW_BUDGET'
FROM budgets_participants;
