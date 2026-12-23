-- Landing-page CMS content plus the recommended-plan flag used by the
-- public pricing section.

ALTER TABLE plans
    ADD COLUMN is_recommended BOOLEAN NOT NULL DEFAULT FALSE;

-- At most one plan may be flagged recommended.
CREATE UNIQUE INDEX uc_plans_is_recommended
    ON plans (is_recommended)
    WHERE is_recommended;

CREATE TABLE cms_home
(
    id                 UUID                        NOT NULL,
    created_at         TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at         TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    headline           TEXT,
    headline_accent    TEXT,
    subheadline        TEXT,
    desktop_image_key  VARCHAR(512),
    mobile_image_key   VARCHAR(512),
    CONSTRAINT pk_cms_home PRIMARY KEY (id)
);

CREATE TABLE cms_features
(
    id           UUID                        NOT NULL,
    created_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    title        VARCHAR(255)                NOT NULL,
    description  TEXT,
    sort_order   INTEGER                     NOT NULL,
    CONSTRAINT pk_cms_features PRIMARY KEY (id)
);

CREATE TABLE cms_steps
(
    id           UUID                        NOT NULL,
    created_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    title        VARCHAR(255)                NOT NULL,
    description  TEXT,
    sort_order   INTEGER                     NOT NULL,
    CONSTRAINT pk_cms_steps PRIMARY KEY (id)
);

CREATE TABLE cms_faqs
(
    id           UUID                        NOT NULL,
    created_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    question     TEXT                        NOT NULL,
    answer       TEXT                        NOT NULL,
    sort_order   INTEGER                     NOT NULL,
    CONSTRAINT pk_cms_faqs PRIMARY KEY (id)
);

-- Website bullets for a plan. References the natural (plan_id, feature_id)
-- pair — deliberately no foreign key: plan updates replace plan_features
-- rows wholesale, and orphaned items are filtered out at read time.
CREATE TABLE cms_plan_items
(
    id           UUID                        NOT NULL,
    created_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    plan_id      UUID                        NOT NULL,
    feature_id   UUID                        NOT NULL,
    label        TEXT,
    sort_order   INTEGER                     NOT NULL,
    visible      BOOLEAN                     NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_cms_plan_items PRIMARY KEY (id),
    CONSTRAINT uc_cms_plan_items_plan_feature UNIQUE (plan_id, feature_id)
);

CREATE INDEX idx_cms_plan_items_plan ON cms_plan_items (plan_id);

-- Seed the home hero copy (images are uploaded later via the admin API).
INSERT INTO cms_home (id, created_at, updated_at, headline, headline_accent, subheadline)
VALUES (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
        'Chat orders,', 'ready to confirm.',
        'BreezyStall reads your shop''s chats in Burmese or mixed Burmese-English, drafts the order, and updates stock when staff confirm.');

-- Seed list content from the copy that used to be hardcoded in the landing app.
INSERT INTO cms_features (id, created_at, updated_at, title, description, sort_order)
VALUES
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Orders from every chat',
     'Customers message you on Messenger, TikTok, Telegram or other channels. Every conversation becomes an order in one place.', 1),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Burmese and mixed-language orders',
     'Burmese, English, or both. Casual messages like ''အနီလေးနှစ်ခု ယူမယ်နော်'' are understood, typos and all.', 2),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'AI-drafted orders',
     'After a quiet moment, the AI extracts items, variants, quantities, changes and cancellations, plus the customer''s name, phone and address.', 3),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Orders that stay current',
     'When a customer changes their mind mid-chat, BreezyStall drafts the edit for staff to approve instead of starting over.', 4),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Stock that stays in sync',
     'Confirming reserves stock, shipping deducts it, cancelling releases it. Product matching handles aliases and fuzzy names.', 5),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'A team that can be trusted',
     'Owners, staff and reviewers get their own logins with role-based permissions, two-factor authentication and audit logs.', 6);

INSERT INTO cms_steps (id, created_at, updated_at, title, description, sort_order)
VALUES
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Connect your shop',
     'Link your chat channels, add your products and stock, and invite your staff with the right roles.', 1),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Chats become order drafts',
     'Customers order in Burmese or mixed Burmese-English on Messenger, TikTok or Telegram. After a quiet period, the AI drafts the order.', 2),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Confirm and run the shop',
     'Staff review, edit and confirm. Stock, orders and audit logs stay in sync from chat to delivery.', 3);

INSERT INTO cms_faqs (id, created_at, updated_at, question, answer, sort_order)
VALUES
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Do customers need to install anything?',
     'No. They keep using Messenger, TikTok, Telegram or whichever chat app they already use. Your staff review orders in any mobile browser, no app store needed.', 1),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'What languages do customers understand?',
     'Burmese, English, or mixed Burmese-English. Customers write however they naturally chat, including abbreviations and typos.', 2),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'What if the AI gets an order wrong?',
     'Nothing is final until your staff confirm it. Reviewers can edit any field, including items, quantities and customer details, before confirming. If the AI fails completely, staff can enter the order with a normal form.', 3),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'Is my shop''s chat data safe?',
     'Each shop''s data is stored in its own isolated database, staff logins support two-factor authentication, and audit logs record every confirm and edit.', 4),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'How long does setup take?',
     'Connect your chat channels, add your products and stock, and invite your staff. Most shops are taking chat orders within days.', 5),
    (gen_random_uuid(), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
     'What happens after the demo?',
     'If BreezyStall fits your shop, we''ll set up your workspace and pick a plan together. You can start on a trial and decide after using it with real chats.', 6);
