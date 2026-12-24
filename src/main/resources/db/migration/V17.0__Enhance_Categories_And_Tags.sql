alter table categories
    add column active boolean not null default true,
    add column transaction_type varchar(50) null;

alter table tags
    add column active boolean not null default true,
    add column transaction_type varchar(50) null;

create table tags_categories
(
    tag_id      bigint not null,
    category_id bigint not null,
    primary key (tag_id, category_id)
);

alter table tags_categories
    add constraint FK_Tags_Categories_Tags
        foreign key (tag_id) references tags (id) on delete cascade;

alter table tags_categories
    add constraint FK_Tags_Categories_Categories
        foreign key (category_id) references categories (id) on delete cascade;
