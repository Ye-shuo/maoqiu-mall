-- ============================================================
-- 毛球日记 · 宠物模块建表脚本
-- 依赖：沿用原项目数据库 tianhai_mall（商品/订单/用户等表已存在）
-- 执行：mysql -uroot -p tianhai_mall < pet-schema.sql
-- ============================================================

USE tianhai_mall;

-- ------------------------------------------------------------
-- 1. 商品表扩展：适用宠物 + 生命阶段（用于筛选与 AI 推荐）
-- ------------------------------------------------------------
ALTER TABLE product
    ADD COLUMN pet_type VARCHAR(16) NOT NULL DEFAULT '通用' COMMENT '适用宠物：犬/猫/通用' AFTER category_id,
    ADD COLUMN life_stage VARCHAR(16) NOT NULL DEFAULT '全阶段' COMMENT '适用阶段：幼年/成年/老年/全阶段' AFTER pet_type;

CREATE INDEX idx_product_pet ON product (pet_type, life_stage);

-- ------------------------------------------------------------
-- 2. 宠物档案
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pet
(
    id         INT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id    INT          NOT NULL COMMENT '主人ID',
    name       VARCHAR(32)  NOT NULL COMMENT '宠物名',
    species    VARCHAR(16)  NOT NULL DEFAULT '猫' COMMENT '种类：犬/猫/其他',
    breed      VARCHAR(32)           DEFAULT '' COMMENT '品种',
    gender     TINYINT      NOT NULL DEFAULT 0 COMMENT '0未知 1公 2母',
    birthday   DATE                  DEFAULT NULL,
    weight     DECIMAL(6, 2)         DEFAULT NULL COMMENT '体重(kg)',
    sterilized TINYINT      NOT NULL DEFAULT 0 COMMENT '是否绝育 0否 1是',
    avatar     VARCHAR(255)          DEFAULT '' COMMENT '头像URL',
    remark     VARCHAR(255)          DEFAULT '',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_pet_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='宠物档案';

-- ------------------------------------------------------------
-- 3. 疫苗 / 驱虫 / 体检记录（时间轴数据源）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pet_vaccine
(
    id         INT UNSIGNED NOT NULL AUTO_INCREMENT,
    pet_id     INT          NOT NULL,
    type       VARCHAR(16)  NOT NULL DEFAULT '疫苗' COMMENT '疫苗/驱虫/体检',
    name       VARCHAR(64)  NOT NULL COMMENT '项目名称，如 猫三联',
    done_date  DATE                  DEFAULT NULL COMMENT '完成日期',
    next_date  DATE                  DEFAULT NULL COMMENT '下次到期日期（提醒依据）',
    hospital   VARCHAR(64)           DEFAULT '',
    remark     VARCHAR(255)          DEFAULT '',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_vaccine_pet (pet_id),
    KEY idx_vaccine_next (next_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='疫苗驱虫记录';

-- ------------------------------------------------------------
-- 4. 提醒（疫苗到期、驱虫到期、复购提醒）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reminder
(
    id          INT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     INT          NOT NULL,
    pet_id      INT                   DEFAULT NULL,
    type        VARCHAR(16)  NOT NULL DEFAULT '疫苗' COMMENT '疫苗/驱虫/体检',
    title       VARCHAR(64)  NOT NULL,
    content     VARCHAR(255)          DEFAULT '',
    remind_date DATE         NOT NULL COMMENT '提醒日期',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    channel     VARCHAR(16)  NOT NULL DEFAULT 'site' COMMENT 'site/mail',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_reminder_user (user_id, status),
    KEY idx_reminder_date (remind_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='站内提醒';

-- ------------------------------------------------------------
-- 5. 演示数据（可选，按需放开；uid 请换成你自己的用户ID）
-- ------------------------------------------------------------
-- INSERT INTO pet (user_id, name, species, breed, gender, birthday, weight, sterilized, remark)
-- VALUES (1, '奶盖', '猫', '布偶', 2, '2026-03-01', 3.20, 0, '肠胃敏感，吃鸡肉味'),
--        (1, '豆豆', '犬', '柯基', 1, '2024-06-15', 12.50, 1, '易胖，控制零食');
-- INSERT INTO pet_vaccine (pet_id, type, name, done_date, next_date, hospital)
-- VALUES (1, '疫苗', '猫三联（第三针）', '2026-09-01', '2027-09-01', '天海宠物医院'),
--        (1, '驱虫', '体内驱虫', '2026-11-01', '2026-12-01', '居家'),
--        (2, '疫苗', '狂犬疫苗', '2026-08-10', '2027-08-10', '天海宠物医院');
