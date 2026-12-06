-- DevMate PostgreSQL baseline for new databases.

CREATE TABLE application (
    application_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    application_status character varying(30) NOT NULL,
    apply_position character varying(30) NOT NULL,
    content text,
    project_id bigint NOT NULL,
    user_id bigint NOT NULL,
    CONSTRAINT application_application_status_check CHECK (((application_status)::text = ANY ((ARRAY['STANDBY'::character varying, 'APPROVAL'::character varying, 'REJECT'::character varying])::text[]))),
    CONSTRAINT application_apply_position_check CHECK (((apply_position)::text = ANY ((ARRAY['PM'::character varying, 'BACKEND'::character varying, 'FRONTEND'::character varying, 'DESIGN'::character varying])::text[])))
);

CREATE SEQUENCE application_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE doc (
    doc_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    method character varying(20) NOT NULL,
    name character varying(30),
    parameter text,
    path text NOT NULL,
    response_example text,
    project_id bigint,
    CONSTRAINT doc_method_check CHECK (((method)::text = ANY ((ARRAY['GET'::character varying, 'POST'::character varying, 'PUT'::character varying, 'DELETE'::character varying])::text[])))
);

CREATE SEQUENCE doc_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE membership (
    membership_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    membership_role character varying(30) NOT NULL,
    membership_status character varying(50) NOT NULL,
    project_id bigint,
    user_id bigint,
    CONSTRAINT membership_membership_role_check CHECK (((membership_role)::text = ANY ((ARRAY['LEADER'::character varying, 'MEMBER'::character varying])::text[]))),
    CONSTRAINT membership_membership_status_check CHECK (((membership_status)::text = ANY ((ARRAY['PARTICIPATION'::character varying, 'DROP'::character varying, 'WAITING'::character varying])::text[])))
);

CREATE SEQUENCE membership_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE notification (
    notification_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    checked boolean NOT NULL,
    content character varying(300) NOT NULL,
    notification_type character varying(32) NOT NULL,
    read_at timestamp(6) with time zone,
    user_id bigint,
    CONSTRAINT notification_notification_type_check CHECK (((notification_type)::text = ANY (ARRAY[('APPLICATION_SUBMITTED'::character varying)::text, ('APPLICATION_ACCEPTED'::character varying)::text, ('APPLICATION_REJECTED'::character varying)::text, ('PROJECT_START'::character varying)::text, ('CHAT_MENTION'::character varying)::text, ('TASK_DUE_SOON'::character varying)::text])))
);

CREATE SEQUENCE notification_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE project (
    project_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    backend_members integer NOT NULL,
    collaborate_style character varying(20) NOT NULL,
    current_backend integer NOT NULL,
    current_design integer NOT NULL,
    current_frontend integer NOT NULL,
    current_pm integer NOT NULL,
    current_size integer NOT NULL,
    design_members integer NOT NULL,
    end_date date,
    frontend_members integer NOT NULL,
    pm_members integer NOT NULL,
    preferred_region character varying(30) NOT NULL,
    project_level character varying(20) NOT NULL,
    project_status character varying(30) NOT NULL,
    recruit_size integer NOT NULL,
    short_description character varying(300) NOT NULL,
    start_date date,
    title character varying(20) NOT NULL,
    CONSTRAINT project_collaborate_style_check CHECK (((collaborate_style)::text = ANY ((ARRAY['ONLINE'::character varying, 'OFFLINE'::character varying, 'HYBRID'::character varying])::text[]))),
    CONSTRAINT project_preferred_region_check CHECK (((preferred_region)::text = ANY ((ARRAY['SEOUL'::character varying, 'GYEONGGIDO'::character varying, 'GANGWONDO'::character varying, 'CHUNGCHEONGDO'::character varying, 'JEOLLANAMDO'::character varying, 'JEOLLABUKDO'::character varying, 'GYEONGSANGNAMDO'::character varying, 'GYEONGSANGBUKDO'::character varying, 'JEJUDO'::character varying])::text[]))),
    CONSTRAINT project_project_level_check CHECK (((project_level)::text = ANY ((ARRAY['BEGINNER'::character varying, 'NOVICE'::character varying, 'INTERMEDIATE'::character varying, 'ADVANCED'::character varying])::text[]))),
    CONSTRAINT project_project_status_check CHECK (((project_status)::text = ANY ((ARRAY['RECRUITING'::character varying, 'IN_PROGRESS'::character varying, 'COMPLETED'::character varying])::text[])))
);

CREATE SEQUENCE project_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE review (
    review_id bigint NOT NULL,
    content text,
    star integer NOT NULL,
    project_id bigint,
    user_id bigint
);

CREATE SEQUENCE review_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE stack (
    stack_id bigint NOT NULL,
    stack_name character varying(20) NOT NULL,
    stack_type character varying(20),
    user_id bigint NOT NULL,
    CONSTRAINT stack_stack_type_check CHECK (((stack_type)::text = ANY ((ARRAY['LANGUAGE'::character varying, 'FRAMEWORK'::character varying, 'IDE'::character varying, 'DEPLOY'::character varying, 'DESIGN'::character varying, 'DB'::character varying])::text[])))
);

CREATE SEQUENCE stack_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE to_do_list (
    to_do_list_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    content text,
    done boolean NOT NULL,
    end_date date,
    "position" character varying(20),
    priority character varying(20) NOT NULL,
    start_date date,
    title character varying(30),
    project_id bigint,
    CONSTRAINT to_do_list_position_check CHECK ((("position")::text = ANY ((ARRAY['PM'::character varying, 'BACKEND'::character varying, 'FRONTEND'::character varying, 'DESIGN'::character varying])::text[]))),
    CONSTRAINT to_do_list_priority_check CHECK (((priority)::text = ANY ((ARRAY['HIGH'::character varying, 'MEDIUM'::character varying, 'LOW'::character varying])::text[])))
);

CREATE SEQUENCE to_do_list_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE users (
    user_id bigint NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    avatar_url character varying(300),
    email character varying(100),
    intro character varying(100),
    name character varying(30),
    nickname character varying(30),
    popularity integer,
    "position" character varying(20),
    preferred_atmosphere character varying(20),
    preferred_collaborate_style character varying(20),
    provider character varying(120) NOT NULL,
    provider_id character varying(80) NOT NULL,
    region character varying(30),
    role character varying(20) NOT NULL,
    skill_level character varying(20),
    CONSTRAINT users_position_check CHECK ((("position")::text = ANY ((ARRAY['PM'::character varying, 'BACKEND'::character varying, 'FRONTEND'::character varying, 'DESIGN'::character varying])::text[]))),
    CONSTRAINT users_preferred_atmosphere_check CHECK (((preferred_atmosphere)::text = ANY ((ARRAY['RELAXED'::character varying, 'BALANCED'::character varying, 'DRIVEN'::character varying])::text[]))),
    CONSTRAINT users_preferred_collaborate_style_check CHECK (((preferred_collaborate_style)::text = ANY ((ARRAY['ONLINE'::character varying, 'OFFLINE'::character varying, 'HYBRID'::character varying])::text[]))),
    CONSTRAINT users_provider_check CHECK (((provider)::text = ANY ((ARRAY['GOOGLE'::character varying, 'GITHUB'::character varying])::text[]))),
    CONSTRAINT users_region_check CHECK (((region)::text = ANY ((ARRAY['SEOUL'::character varying, 'GYEONGGIDO'::character varying, 'GANGWONDO'::character varying, 'CHUNGCHEONGDO'::character varying, 'JEOLLANAMDO'::character varying, 'JEOLLABUKDO'::character varying, 'GYEONGSANGNAMDO'::character varying, 'GYEONGSANGBUKDO'::character varying, 'JEJUDO'::character varying])::text[]))),
    CONSTRAINT users_skill_level_check CHECK (((skill_level)::text = ANY ((ARRAY['BEGINNER'::character varying, 'NOVICE'::character varying, 'INTERMEDIATE'::character varying, 'ADVANCED'::character varying])::text[])))
);

CREATE SEQUENCE users_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE ONLY application
    ADD CONSTRAINT application_pkey PRIMARY KEY (application_id);

ALTER TABLE ONLY doc
    ADD CONSTRAINT doc_pkey PRIMARY KEY (doc_id);

ALTER TABLE ONLY membership
    ADD CONSTRAINT membership_pkey PRIMARY KEY (membership_id);

ALTER TABLE ONLY notification
    ADD CONSTRAINT notification_pkey PRIMARY KEY (notification_id);

ALTER TABLE ONLY project
    ADD CONSTRAINT project_pkey PRIMARY KEY (project_id);

ALTER TABLE ONLY review
    ADD CONSTRAINT review_pkey PRIMARY KEY (review_id);

ALTER TABLE ONLY stack
    ADD CONSTRAINT stack_pkey PRIMARY KEY (stack_id);

ALTER TABLE ONLY to_do_list
    ADD CONSTRAINT to_do_list_pkey PRIMARY KEY (to_do_list_id);

ALTER TABLE ONLY application
    ADD CONSTRAINT uk_application UNIQUE (project_id, user_id);

ALTER TABLE ONLY membership
    ADD CONSTRAINT uk_membership UNIQUE (project_id, user_id);

ALTER TABLE ONLY review
    ADD CONSTRAINT uk_review UNIQUE (project_id, user_id);

ALTER TABLE ONLY stack
    ADD CONSTRAINT uk_stack UNIQUE (user_id, stack_name, stack_type);

ALTER TABLE ONLY users
    ADD CONSTRAINT uk_user UNIQUE (email);

ALTER TABLE ONLY users
    ADD CONSTRAINT uk_user_nickname UNIQUE (nickname);

ALTER TABLE ONLY users
    ADD CONSTRAINT uk_user_provider UNIQUE (provider, provider_id);

ALTER TABLE ONLY users
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);

ALTER TABLE ONLY membership
    ADD CONSTRAINT fk3577btyra3cyfm4fu459ph8un FOREIGN KEY (project_id) REFERENCES project(project_id);

ALTER TABLE ONLY doc
    ADD CONSTRAINT fk4uvqday2e5t37vo5mlfh21ama FOREIGN KEY (project_id) REFERENCES project(project_id);

ALTER TABLE ONLY review
    ADD CONSTRAINT fk6cpw2nlklblpvc7hyt7ko6v3e FOREIGN KEY (user_id) REFERENCES users(user_id);

ALTER TABLE ONLY membership
    ADD CONSTRAINT fk7ccx5hs0p61m5wrwywf0q2cdv FOREIGN KEY (user_id) REFERENCES users(user_id);

ALTER TABLE ONLY application
    ADD CONSTRAINT fkawte0mbtubellxed1dvpoxhdj FOREIGN KEY (user_id) REFERENCES users(user_id);

ALTER TABLE ONLY stack
    ADD CONSTRAINT fkcluc1dekwjfoxki1hd8o3w2f5 FOREIGN KEY (user_id) REFERENCES users(user_id);

ALTER TABLE ONLY review
    ADD CONSTRAINT fkcv4hm14o255rb1jfsk9nmp0kp FOREIGN KEY (project_id) REFERENCES project(project_id);

ALTER TABLE ONLY notification
    ADD CONSTRAINT fknk4ftb5am9ubmkv1661h15ds9 FOREIGN KEY (user_id) REFERENCES users(user_id);

ALTER TABLE ONLY to_do_list
    ADD CONSTRAINT fkpfyion42opmtd3f3yq9wie3mi FOREIGN KEY (project_id) REFERENCES project(project_id);

ALTER TABLE ONLY application
    ADD CONSTRAINT fkrxh04lcvhpj4owpuk43oa0njh FOREIGN KEY (project_id) REFERENCES project(project_id);
