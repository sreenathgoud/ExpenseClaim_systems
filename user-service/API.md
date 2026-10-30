# User Service API

All endpoints require `Authorization: Bearer <JWT>` except `POST /api/auth/login`.
Tokens are issued by User Service; use the configured issuer and RSA public key to
validate them. The JWT subject is the user ID and the `role` claim contains the
user role.
Changing an account's role or active status does not revoke already-issued
tokens; a token already issued remains valid until its expiry (15 minutes by
default).

## Access policy

| Routes | Access |
|---|---|
| `POST /api/auth/login` | Public |
| `GET/PUT /api/users/me` | Any authenticated user; only the token subject's account |
| `PUT /api/users/me/password` | Any authenticated user; changes only the token subject's password |
| `GET /api/employees/me` | Any authenticated user; only the employee profile linked to the token subject |
| Other `/api/users/**`, `/api/employees/**`, `/api/departments/**` routes | `ADMIN` only |

`MANAGER` and `FINANCE_EXECUTIVE` currently receive no additional data access.
Employee account/profile creation is performed together by the admin-only
`POST /api/employees` endpoint; the service sets the account role to `EMPLOYEE`
and activates the account. Clients cannot choose those fields.

## Login

`POST /api/auth/login`

```json
{"username":"alice","password":"example-password"}
```

Returns an access token, token type, expiry in seconds, and the authenticated
user's identity and role. Inactive accounts and invalid credentials are rejected.

## Create an employee account and profile

`POST /api/employees` (admin only)

```json
{
  "username":"alice",
  "password":"example-password",
  "fullName":"Alice Smith",
  "email":"alice@example.com",
  "departmentId":1
}
```

Returns `201 Created` with the employee profile. User and employee records are
created in one transaction; the password is stored as a BCrypt hash.

## Self-service

- `GET /api/users/me` returns the authenticated user's account.
- `PUT /api/users/me` updates only the username: `{"username":"alice-new"}`.
- `PUT /api/users/me/password` changes the password after checking the current
  password: `{"currentPassword":"old-password","newPassword":"new-password"}`.
- `GET /api/employees/me` returns the employee profile associated with the JWT
  subject, or `404` when that account has no employee profile.

## Admin account and profile management

- `GET /api/users`, `GET /api/users/{id}`, `GET /api/users/username/{username}`
- `PUT /api/users/{id}` updates the username only.
- `PATCH /api/users/{id}/access` changes role and active status:
  `{"role":"MANAGER","active":true}`.
- `DELETE /api/users/{id}`
- Employee list/read/update/delete routes under `/api/employees/**`.
- Department CRUD routes under `/api/departments/**`.
- `PUT /api/employees/{id}` updates `fullName`, `email`, and `departmentId`;
  the linked user account cannot be changed through this profile update.

The former generic `POST /api/users` creation route is not used; create employee
accounts through `POST /api/employees` so account and profile creation stay
consistent.
