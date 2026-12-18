-- Home page banners — MySQL
--
-- dev  (ddl-auto=update): Hibernate creates this table by itself; nothing to run.
-- prod (ddl-auto=validate): run once before deploying the new backend.

CREATE TABLE IF NOT EXISTS home_banners (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    created_at    DATETIME(6)   NULL,
    updated_at    DATETIME(6)   NULL,
    title         VARCHAR(80)   NOT NULL,
    subtitle      VARCHAR(200)  NULL,
    badge_text    VARCHAR(30)   NULL,
    cta_text      VARCHAR(30)   NULL,
    cta_link      VARCHAR(300)  NULL,
    image_url     VARCHAR(500)  NULL,
    theme         VARCHAR(20)   NOT NULL,
    effect        VARCHAR(20)   NOT NULL,
    starts_at     DATETIME(6)   NULL,
    ends_at       DATETIME(6)   NULL,
    display_order INT           NOT NULL,
    active        BIT(1)        NOT NULL,
    PRIMARY KEY (id),
    KEY idx_home_banners_active_order (active, display_order)
);
