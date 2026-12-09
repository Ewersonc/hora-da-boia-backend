-- Intervalo de preparo da mesa entre reservas e passo da grade de horários, agora configuráveis.
-- intervalo_preparo_minutos: tempo livre exigido na mesma mesa antes e depois de cada reserva.
-- passo_minutos: distância entre os horários de início oferecidos (antes era fixo em 30).
ALTER TABLE configuracao_reserva
    ADD COLUMN intervalo_preparo_minutos INT NOT NULL DEFAULT 15,
    ADD COLUMN passo_minutos             INT NOT NULL DEFAULT 15;

ALTER TABLE configuracao_reserva
    ADD CONSTRAINT chk_config_preparo CHECK (intervalo_preparo_minutos BETWEEN 0 AND 240),
    ADD CONSTRAINT chk_config_passo   CHECK (passo_minutos BETWEEN 5 AND 120);

-- Só troca a duração que ainda é o valor original de 120 minutos; quem já ajustou mantém o seu valor.
UPDATE configuracao_reserva SET duracao_minutos = 90 WHERE id = 1 AND duracao_minutos = 120;
