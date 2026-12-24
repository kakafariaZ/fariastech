create table usuarios(id bigserial primary key, nome text not null, email text not null unique,
 senha_hash text not null, ativo boolean not null default true, criado_em timestamptz not null default now());
create table clientes(id bigserial primary key, nome text not null, telefone varchar(13) not null,
 whatsapp varchar(13), cpf varchar(11) unique, endereco text, bairro text, cidade text, estado char(2), cep varchar(8),
 observacoes text, criado_em timestamptz not null default now(), atualizado_em timestamptz not null default now(),
 arquivado_em timestamptz);
create table orcamentos(id bigserial primary key, numero text not null unique,
 cliente_id bigint not null references clientes, tipo_aparelho text not null, marca text, modelo text,
 polegadas int check(polegadas>0), numero_serie text, defeito_relatado text not null, diagnostico text,
 tipo_servico text not null, regra_aplicada text, valor_referencia numeric(12,2), link_referencia text,
 mao_de_obra_calculada numeric(12,2), mao_de_obra numeric(12,2) not null check(mao_de_obra>=0),
 mao_de_obra_manual boolean not null default false,
 custo_pecas numeric(12,2) not null default 0, valor_pecas numeric(12,2) not null default 0,
 frete numeric(12,2) not null default 0 check(frete>=0), acrescimos numeric(12,2) not null default 0 check(acrescimos>=0),
 desconto numeric(12,2) not null default 0 check(desconto>=0), valor_total numeric(12,2) not null check(valor_total>=0),
 prazo_entrega date, garantia_dias int check(garantia_dias>=0), observacoes text,
 status text not null default 'ORCAMENTO' check(status in('ORCAMENTO','AGUARDANDO_APROVACAO','APROVADO','RECUSADO')),
 criado_em timestamptz not null default now(), atualizado_em timestamptz not null default now());
create table pecas_orcamento(id bigserial primary key, orcamento_id bigint not null references orcamentos,
 nome text not null, quantidade int not null check(quantidade>0),
 custo_unitario numeric(12,2) not null check(custo_unitario>=0),
 preco_cobrado_unitario numeric(12,2) not null check(preco_cobrado_unitario>=0),
 link_referencia text, observacoes text);
create sequence numero_os_seq;
create table ordens_servico(id bigserial primary key, orcamento_id bigint not null unique references orcamentos,
 numero text not null unique, status text not null default 'APROVADO'
 check(status in('APROVADO','EM_BANCADA','PRONTO','ENTREGUE')),
 data_entrada date not null, previsao_entrega date, data_conclusao date, data_retirada date,
 acessorios text, estado_fisico text, diagnostico_tecnico text, garantia_dias int, observacoes text,
 criado_em timestamptz not null default now());
create table pagamentos(id bigserial primary key, ordem_servico_id bigint not null references ordens_servico,
 valor numeric(12,2) not null check(valor>0),
 forma_pagamento text not null check(forma_pagamento in('PIX','DINHEIRO','DEBITO','CREDITO','TRANSFERENCIA','OUTROS')),
 data_pagamento date not null, observacoes text, criado_em timestamptz not null default now());
create table historico_status(id bigserial primary key, ordem_servico_id bigint not null references ordens_servico,
 status_anterior text, status_novo text not null, observacao text, criado_em timestamptz not null default now());
create table anexos(id bigserial primary key, ordem_servico_id bigint not null references ordens_servico,
 nome_arquivo text not null, caminho_arquivo text not null, tipo_arquivo text not null,
 criado_em timestamptz not null default now());
create table configuracoes(id bigserial primary key, chave text not null unique, valor text,
 atualizado_em timestamptz not null default now());
create index on clientes(nome); create index on clientes(telefone);
create index on orcamentos(cliente_id); create index on orcamentos(status);
create index on ordens_servico(status); create index on pagamentos(ordem_servico_id);

-- orçamento aprovado é imutável
create function proteger_orcamento() returns trigger language plpgsql as $$
begin
 if old.status='APROVADO' then raise exception 'Orçamento aprovado não pode ser alterado'; end if;
 if tg_op='DELETE' then return old; end if; return new;
end $$;
create trigger orcamento_imutavel before update or delete on orcamentos for each row execute function proteger_orcamento();
create function proteger_pecas() returns trigger language plpgsql as $$
begin
 if exists(select 1 from orcamentos where status='APROVADO' and id in(
   case when tg_op<>'INSERT' then old.orcamento_id end, case when tg_op<>'DELETE' then new.orcamento_id end))
 then raise exception 'Peças de orçamento aprovado não podem ser alteradas'; end if;
 if tg_op='DELETE' then return old; end if; return new;
end $$;
create trigger pecas_imutaveis before insert or update or delete on pecas_orcamento for each row execute function proteger_pecas();
