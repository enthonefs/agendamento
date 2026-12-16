# Sistema de Agendamento

Backend REST para um site de agendamento de serviços. O fluxo principal é: o cliente escolhe serviço, profissional e horário; depois consegue consultar, cancelar ou reagendar seus compromissos.

## Stack e camadas

- Java 21, Spring Boot 4, Spring Web, Spring Data JPA e Bean Validation.
- Spring Security com autenticação HTTP Basic e senhas armazenadas com BCrypt.
- MySQL em produção/desenvolvimento e H2 nos testes.
- `controller`: entrada HTTP e transformação para DTOs.
- `business`: casos de uso e regras de agenda.
- `infrastructure/entity`: persistência e estados armazenados.
- `infrastructure/repository`: acesso ao banco.
- `infrastructure/config` e `infrastructure/exceptions`: configuração técnica e erros HTTP.

## Regras de negócio atuais

- Só barbeiros ativos podem receber novos agendamentos.
- Um barbeiro não pode ter agendamentos com intervalos sobrepostos; profissionais diferentes podem trabalhar no mesmo horário.
- Serviços possuem duração e podem ser ativados ou desativados. Serviços antigos sem duração usam 30 minutos por compatibilidade.
- Jornadas podem ser configuradas por dia e por múltiplos intervalos de horário para cada barbeiro.
- Bloqueios de agenda representam folgas, pausas ou indisponibilidades temporárias.
- Clientes só podem confirmar agendamentos quando o barbeiro possui jornada configurada; o fluxo administrativo legado mantém compatibilidade.
- Horários cancelados liberam o slot.
- Apenas agendamentos `AGUARDANDO` podem ser reagendados ou cancelados pelo cliente.
- Transições administrativas permitidas: `AGUARDANDO -> EM_ATENDIMENTO -> FINALIZADO` ou `AGUARDANDO -> CANCELADO`.
- O horário precisa estar no futuro e o telefone do cliente é armazenado apenas com 10 ou 11 dígitos.
- O cadastro público usa `POST /cliente` com `nome`, `telefone` e `senha`; o login usa `POST /cliente/login`.
- Após o login, o frontend deve enviar `Authorization: Basic base64(telefone:senha)` nas demais requisições.

## Principais endpoints

| Fluxo | Método | Rota |
|---|---|---|
| Listar agendamentos administrativos | GET | `/agendamento?page=0&size=20&sort=horario,asc` |
| Consultar agenda do dia | GET | `/agendamento?data=2026-11-26` |
| Consultar compromissos do cliente | GET | `/agendamento/cliente/{clienteId}` |
| Criar agendamento | POST | `/agendamento` |
| Criar agendamento do cliente autenticado | POST | `/agendamento/meu` |
| Consultar agendamentos do cliente autenticado | GET | `/agendamento/meus` |
| Reagendar | PUT | `/agendamento/{id}` |
| Cancelar sem apagar histórico | DELETE | `/agendamento/{id}` |
| Alterar status operacional | PATCH | `/agendamento/{id}/status?status=EM_ATENDIMENTO` |
| Listar profissionais disponíveis para escolha | GET | `/barbeiro/ativos` |
| Listar serviços ativos | GET | `/servico/ativos` |
| Consultar horários disponíveis | GET | `/disponibilidade?servicoId=1&barbeiroId=2&data=2026-11-26` |
| Configurar jornada do barbeiro | GET/POST/DELETE | `/barbeiro/{id}/jornada` |
| Configurar bloqueios e folgas | GET/POST/DELETE | `/barbeiro/{id}/bloqueios` |
| Login do cliente | POST | `/cliente/login` |

O cadastro e a manutenção de clientes, serviços e barbeiros continuam disponíveis nos recursos `/cliente`, `/servico` e `/barbeiro`.

## Executar localmente

Configure as propriedades de banco por variáveis `SPRING_DATASOURCE_*` ou em um profile local. Para subir banco e aplicação com Docker:

```bash
export DB_NAME=agendamento
export DB_USER=agendamento
export DB_PASSWORD=altere-esta-senha
docker compose up --build
```

Para executar apenas os testes:

```bash
./mvnw test
```

`APP_CORS_ALLOWED_ORIGINS` aceita uma lista separada por vírgulas, por exemplo `http://localhost:5173,http://localhost:3000`. A API retorna erros padronizados com `status`, `message`, `path` e `fieldErrors`.

## Próximas evoluções antes de produção

- Substituir a autenticação Basic por sessão segura ou tokens em cookie HttpOnly.
- Adicionar notificações de confirmação/lembrete.
- Revisar a política operacional de criação e manutenção de contas `ADMIN`.

As alterações estruturais do banco são controladas pela migração Flyway `V1__preparar_portal_cliente.sql`. Registros antigos sem perfil são migrados para `ADMIN` para preservar o dashboard; revise esses registros e altere os clientes que não devem manter acesso administrativo antes de disponibilizar o portal em produção.
