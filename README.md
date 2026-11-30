# Stock Flow

Sistema acadêmico para controle de almoxarifado. A aplicação mantém almoxarifes, fornecedores e itens, registra entradas e saídas e guarda auditoria das movimentações.

## Organização

O backend Spring Boot segue as camadas `application` (DTOs e serviços), `domain` (entidades, interfaces, repositórios e value objects), `infra` (configuração, DTOs externos e integrações) e `presentation` (controllers). Os repositórios do domínio estendem `JpaRepository`. O cliente JavaFX fica em `back`; o frontend usa Next.js, TypeScript, Tailwind CSS e Axios, com componentes, Redux, serviços e tipos organizados em `front/app`. As páginas de listagem consultam a API e mostram dados reais nestas rotas:

- `/almoxarifes`: responsáveis pelas movimentações.
- `/fornecedores`: empresas fornecedoras.
- `/itens`: cadastro e saldo atual.
- `/movimentacoes`: entradas e saídas do estoque.
- `/historico`: auditoria das alterações.

## Banco de dados e segredo do JWT

O backend usa PostgreSQL no banco `stockflow`, em `localhost:5432`. A URL, o usuário e a senha estão em `src/main/resources/application.properties`; ajuste esses valores se o PostgreSQL local usar outros dados. O Hibernate atualiza o esquema com `ddl-auto=update`, e o SQL fica visível no console durante o desenvolvimento.

A chave de assinatura JWT fica na propriedade `spring.secretkey` do mesmo arquivo. Ela deve ter pelo menos 32 bytes e permanecer igual enquanto houver tokens que precisem continuar válidos. A validade dos tokens fica em `spring.tempo_expiracao` (em minutos).

## Login e autenticação

Abra `/login` e use a opção **Criar conta** para registrar uma empresa e sua primeira conta administradora. Um registro antigo ainda sem senha pode definir uma pela primeira vez informando o mesmo e-mail e CPF.

- `POST /api/auth/registrar`: cria uma empresa com sua primeira conta administradora ou ativa um registro antigo sem senha.
- `POST /api/auth/login`: valida e-mail e senha e devolve um token JWT do tipo Bearer.
- `POST /api/bootstrap/admin`: cria a primeira empresa e o primeiro administrador usando a variável de ambiente `APP_BOOTSTRAP_KEY`; só fica disponível enquanto não houver administrador no banco.
- As rotas de negócio exigem `Authorization: Bearer <token>` e isolam os dados por empresa. O gerenciamento de almoxarifes é restrito a administradores.

As senhas são gravadas como hash BCrypt. Cada token emitido é registrado no banco e validado contra esse registro; o logout remove a sessão correspondente.

No frontend, o token e os dados do usuário ficam na store Redux em memória; atualizar ou fechar a página encerra a sessão local e exige novo login. O estado do painel também é gerenciado no Redux. O serviço Axios injeta o token nas chamadas protegidas e encerra a sessão ao receber HTTP 401.

### Configuração inicial pela aplicação JavaFX

Defina `APP_BOOTSTRAP_KEY` no ambiente usado para iniciar a API, com uma chave aleatória de pelo menos 32 caracteres. No PowerShell, defina a variável na mesma sessão antes de iniciar o backend:

```powershell
$env:APP_BOOTSTRAP_KEY = Read-Host "Digite uma chave aleatória com pelo menos 32 caracteres"
.\mvnw.cmd spring-boot:run
```

No IntelliJ, a variável também pode ser definida em **Run Configuration > Environment variables**. Na pasta `back`, rode `mvn javafx:run` e informe no aplicativo JavaFX a mesma chave e os dados da empresa e do administrador. O endpoint de bootstrap recusa novas inicializações depois que já existe um administrador. Para remover a chave do processo, pare a API, limpe `APP_BOOTSTRAP_KEY` do ambiente e reinicie-a. Veja [back/README.md](back/README.md) para detalhes.

## Documentação da API

Com o backend ativo, a interface Swagger fica em <http://localhost:8080/swagger-ui.html>.

### Demonstrar o CRUD pela Swagger UI

1. Abra `POST /api/auth/registrar` e crie uma conta de almoxarife, ou use uma conta já cadastrada.
2. Execute `POST /api/auth/login` com o e-mail e a senha. Copie o valor de `token` da resposta.
3. Clique em **Authorize**, cole o token e confirme. A interface envia o cabeçalho `Authorization: Bearer ...` nas rotas protegidas.
4. Para demonstrar o CRUD de itens, crie primeiro um fornecedor em `POST /api/fornecedores` e use o `id` retornado em `fornecedorId` no `POST /api/itens`.
5. Use `GET /api/itens` para listar e `PUT /api/itens/{id}` para editar o item. A resposta de criação informa o `id` para as próximas operações.

O botão **Authorize** envia o JWT apenas nas operações marcadas como protegidas. O endpoint de login permanece público para permitir obter o token.

## Executar no Windows

Requisitos: JDK 17, PostgreSQL, Node.js 20.9 ou superior e npm.

1. Confirme que o banco `stockflow` existe e confira os dados de conexão em `src/main/resources/application.properties`.
2. Inicie o backend na raiz do projeto:

       .\mvnw.cmd spring-boot:run

3. Em outro terminal, inicie o Next.js:

       cd front
       npm.cmd install
       npm.cmd run dev

4. Acesse <http://localhost:3000>, crie ou ative a conta e faça login.

O CORS do backend libera `http://localhost:3000` para as rotas `/api/**`.
