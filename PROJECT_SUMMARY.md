# WBAIC Project Monitoring System — developer handoff

Last checked 2026-12-23. This repository is the Spring Boot backend. The seven Figma screens supplied in chat describe the intended project workflow.

## Resume here

**Submitted project updates implemented.** V19 is latest. Applied MySQL V19 checksum is 2056884234. Keep DROP TEMPORARY TABLE in V19 and adapt syntax only in the H2 test. Next verify live MySQL transactions, concurrent changes and JWT integration on an isolated database. Pending release and financial progress formulas need confirmation.

Project type is optional free text. Use projectType (up to 150 characters) in basic-info creation and updates, resume, review, listing and details. Omission preserves the saved value, blank or null clears it. The projectType query parameter matches case-insensitive substrings. Remove projectTypeId and projectTypeName from client integrations. V18 copies existing master names to projects.project_type. V19 checks linked values before dropping the old FK, project_type_id and project_types. Review mismatches before deployment, including intentional edits or clears since V18. The standalone /project-types API has been removed.

### Submitted project updates

All routes below use /api/v1/project-updates/{id}. Require active users, current assignment except global admins, SUBMITTED state, and current project version on writes. A stale version returns 409. Refresh version after every successful write. V17 adds ordered project_activity and transactional project_update_audit records. No historical backfill.

- GET /options returns permissions and scoped dropdowns. CMD and DEVELOPER_ADMIN edit every submitted project. PROJECT_HEAD and EE edit their assigned projects. EE must retain the existing EE in a full replacement officer list. Project code, creator, creation time and financial year are protected.
- PUT /basic-info, /locations, /financial, /timeline and /officers reuse creation payloads. Status and upper-level financial progress use /timeline. Financial progress is entered by management while the calculation rule is unresolved. Only the changed section is checked for completeness.
- POST /progress accepts {"version":3,"physicalProgress":45.25,"progressAsOfDate":"2026-12-23","note":"Pier complete","requirement":"More gravel"}. Physical percentage and date are paired. A note or requirement alone is allowed. All current roles can record progress. AE and JE cannot change financial progress, status, deadline, assignments or other management fields.
- POST /documents reuses Step 06 metadata and files. AE/JE may upload validated images only, never sanction orders. Managers can upload supported files and DELETE /documents/{documentId}?version=3. Use the existing project-documents routes for reading.
- GET /activity returns version and ordered progress and extension events. For each requestId the latest event gives nextRole. POST /extensions accepts {"version":3,"requestedDate":"2027-04-30","reason":"Monsoon delays"}. Require a later date, incomplete project and no other pending review. JE starts with AE, AE starts with EE. POST /extensions/{requestId}/review accepts {"version":4,"decision":"FORWARD","reason":"Site report checked"}. AE forwards to EE, EE forwards to PROJECT_HEAD. Each stage can REJECT and only the assigned PROJECT_HEAD can APPROVE. Approval applies the date immediately. A direct management deadline change or completion supersedes pending review.
- POST /extensions/{requestId}/acknowledge?version=5 returns the decision through the sending roles in reverse order, ending with requester acknowledgement. These are in-app events with no external notifications. Current assignees inherit their role's pending work.
- GET /history?size=10 is restricted to global admins. Use beforeId from the last auditId for older records (size 1–50). Records include actor, role, time, section, resulting version, before/after project metadata and latest activity. No file bytes. Logging covers submitted updates through this module, excluding draft edits.

### Submitted project reads

- GET /api/v1/projects lists SUBMITTED projects only. Active CMD and DEVELOPER_ADMIN see all. PROJECT_HEAD, EE, AE and JE need the latest assignment for their current role and ID. Visibility is applied before counting and paging. GET /api/v1/projects/{id} uses the same scope, returning 404 for inaccessible or missing records. Details include all saved sections, master names, current officer names and employee codes, and document metadata. No new writes.
- Combine optional query parameters with AND. search matches literal case-insensitive substrings of project name, code or legacy reference. Exact filters include financialYear (YYYY-YY), entryType, csr, priority, projectStatus, reportingFrequency, divisionId, schemeId, orderingAuthorityId, executingAgencyId, officerId and officerRole. Officer filters match the same current assignment and can select a teammate within the viewer's scope.
- Location filters state, district, block, municipality, panchayatSamity, gramPanchayat, village, siteName and pinCode match the same site, case-insensitive exact text. Results display primary district and site even if another site matches. Inclusive bounds startFrom/startTo and expectedCompletionFrom/expectedCompletionTo use YYYY-MM-DD. minSanctionedAmount/maxSanctionedAmount are inclusive.
- page defaults to 0, size to 20 (1–100), direction to DESC (or ASC). sortBy defaults to updatedAt. Other values are createdAt, projectName, projectCode, financialYear, sanctionedAmount, physicalProgress, financialProgress, workOrderStartDate and expectedCompletionDate. ID breaks ties.
- Example GET /api/v1/projects?financialYear=2023-24&projectStatus=ONGOING&district=Howrah&csr=false&sortBy=projectName&direction=ASC&page=0&size=20

### Creation workflow

- Step 07 GET /api/v1/project-creation/{id}/review returns data.project and data.validationErrors. POST /api/v1/project-creation/{id}/submit with {"version":3} (use current version) locks the draft, revalidates, returns 400 with validationErrors for incomplete drafts or 409 for stale versions. Active CMD and DEVELOPER_ADMIN only. Direct SUBMITTED transition, no approval stage. V16 project_code_sequences uses the selected FY start and transactional upsert, with V10 unique project code. Submitted projects leave draft routes.
- Provisional submission requirements: name, selectable FY, priority, four active basic masters, exactly one primary site, state/district/block or municipality/site name/PIN for each site, six financial inputs, timeline status/start/expected completion/as-of date/both percentages, reporting frequency unless completed, all four active officers. Completed requires actual completion and 100% physical progress only. Documents optional pending confirmation, attached types must be active.
- Step 06 writes are DRAFT only, active CMD and DEVELOPER_ADMIN. Submitted file reads allow global admins and currently assigned active users with matching roles. POST /api/v1/project-documents/{id} multipart with repeated files and one metadata part (application/json) containing version, documentTypeId, title, optional memo, documentDate and sanctionOrder. Batch shares metadata. Single sanction file per draft, remove before replacement. GET same route lists metadata, append /{documentId} for details, /{documentId}/download?preview=true for inline PDF/images or attachment for Office. DELETE /{documentId}?version=... removes metadata and bytes. Writes return updated draft including documents and sanctionDocumentId. Reuse this upload route from Step 03.
- V15 stores ordered metadata and separate MySQL LONGBLOB files transactionally. Check MySQL packet size and proxy limits before deployment. Limits 15 MB/file, 64 MB/request, 25 MP images, 4096 entries and 64 MiB expanded Office archives. Format checks only, no malware scanner. Test V15, rollback and full JWT multipart flow against isolated MySQL.
- Step 05 PUT /api/v1/project-creation/{id}/officers takes version and the full officers list of {role, officerId}. Omitted roles are removed, [] clears all. Draft responses return current assignments only. One active user per role for now (PROJECT_HEAD, EE, AE, JE). Revalidate on submission. V14 project_officer_assignments records ordered changes including editor and timestamp. Latest change per project and role determines the current officer, null means removal. Never grant access from historical rows.
- Step 04 PUT /api/v1/project-creation/{id}/timeline requires version. Omit unchanged fields, send null to clear. V13 adds project_timelines. Draft timeline fields are workOrderStartDate, expectedCompletionDate, actualCompletionDate, progressAsOfDate, physicalProgress, financialProgress, projectStatus and reportingFrequency. Both percentages are manual (0–100, two decimals). Completion dates cannot precede start. Assumptions for review: durationDays is elapsed days from start to expected completion. nextDueDate is one reporting interval after progressAsOfDate, omitted or null for COMPLETED. Defer completeness checks to submission.
- Step 03 PUT /api/v1/project-creation/{id}/financial requires version. Send edited fields only. Explicit null clears a field. Draft responses include financial with sanctionedAmount, workOrderValue, receivedFunds, initialExpenditure (nonnegative DECIMAL(19,2)), sanctionOrderNumber (100 characters) and sanctionOrderDate (ISO date). V12 adds project_financial_details as a secondary table. Response-only balance and pendingFund use the proposed formulas below when both inputs exist. Sanction file linking uses Step 06.

- Implemented 29 master/form endpoints, 4 draft endpoints 7 creation endpoints and 5 document endpoints. V10__create_projects.sql adds projects, nullable basic fields and master foreign keys, UUID, version, audit fields, CSR and separate submission status. Step 01 implemented by ProjectCreationController and ProjectCreationService. PUT /api/v1/project-creation/{id}/basic-info requires version from create/resume (409 if stale). Send only edited fields. Explicit null clears nullable fields, while null entryType or csr preserves the current value. Supports projectName, entryType, legacyReference, financialYear, csr, priority, description, divisionId, projectType, schemeId, orderingAuthorityId and executingAgencyId. Supplied IDs must be active. Resume returns saved fields. Revalidate all required fields on final submission.
- Active CMD and DEVELOPER_ADMIN share drafts under the global access assumption. ProjectDraftController and ProjectDraftService enforce access. POST /project-drafts accepts no body, {} or optional projectName (max 255), entryType (default NEW) and csr (default false). Returns 201 with data.id. Code remains null until submission.
- GET /project-drafts?page=0&size=20 lists DRAFT only, newest changes first, size 1–100. GET /project-drafts/{id} resumes. DELETE /project-drafts/{id} locks the draft and marks DISCARDED while retaining creator and updating editor. Missing/non-draft IDs return 404. Preserve this guard when adding submission.
- Reuse BaseEntity and existing enums. Verify migration, row locking, simultaneous edits and real JWT access against an isolated test database. Update this handoff as work lands.

## Existing code

Java 21, Spring Boot 4.2.0, Maven wrapper, MySQL, Flyway, Spring Data JPA, Lombok, Spring Security JWT, Swagger/OpenAPI. Base package `src/main/java/com/agro/projectmonitoring`. Migrations live in `src/main/resources/db/migration`. All routes below are relative to `/api/v1`.

- V1 departments, V2 users, V3 OTP verifications. POST `/auth/otp/request` and `/auth/otp/verify`. GET `/user-registration/roles`, POST `/user-registration/register`, GET `/user/me`. User management under `/user`.
- Roles are CMD, DEVELOPER_ADMIN (called Developer in the UI), PROJECT_HEAD, EE, AE and JE. Existing role creation rules are in `enums/Role.java`. They do not establish project assignments.
- Phase 1 has five masters × five endpoints. Each supports POST and GET at its root, GET and PUT at `/{id}`, PATCH at `/{id}/status` with an active boolean. List parameters are search, active, page and size. Unique code/name, soft deactivation and creator/editor tracking.

| Migration | Controller | Root |
| --- | --- | --- |
| V4 | DivisionController | /divisions |
| V6 | SchemeController | /schemes |
| V7 | OrderingAuthorityController | /ordering-authorities |
| V8 | ExecutingAgencyController | /executing-agencies |
| V9 | DocumentTypeController | /document-types |

Ordering Authority is independent of Department. Schemes currently have no division dependency. All 25 master and four form endpoints are restricted to active CMD and DEVELOPER_ADMIN.

### Phase 2 — implemented GET endpoints

| Route | Behavior |
| --- | --- |
| /financial-years | currentFinancialYear and descending financialYears. April–March, Asia/Kolkata. Defaults for project.financial-year.start-year and project.financial-year.future-years are 2000 and 1. No master table. |
| /project-forms/options | Active divisions, schemes, orderingAuthorities, executingAgencies and documentTypes. Each option has id, code and name. |
| /project-forms/metadata | projectEntryTypes, priorities, projectStatuses and reportingFrequencies from enums. |
| /project-forms/officers?role=EE | Required role is PROJECT_HEAD, EE, AE or JE. Active users sorted by name and employee code. Returns id, fullName, employeeCode and role. |

User has department and createdByUserId. There is no supervisor or district/block assignment. Do not infer reporting lines from the account creator. Officer filtering currently uses role and active status only.

## Project workflow — implemented through Step 07

Support Save Draft throughout. Reuse the draft UUID across steps. Validate completeness at final submission. Keep submission state separate from physical project status.

1. **Basic information.** NEW or EXISTING, optional legacy reference, name, selected financial year, division, optional free-text project type, scheme, ordering authority, executing agency, priority (NORMAL/HIGH/CRITICAL), description up to 500 characters. **CSR is a boolean** (`csr` in JSON, `is_csr` in SQL, default false). Include in creation, update, review, details and listing filters. No CSR master.
2. **Locations implemented.** V11 project_locations stores an ordered @ElementCollection. PUT /api/v1/project-creation/{id}/locations accepts version and locations. Replace the full ordered list, [] clears all. Drafts allow incomplete sites and zero or one primary (primary defaults false). Resume returns locations. One project can have multiple sites with exactly one primary on submission. All fields must work manually today. State, district, block, municipality, Panchayat Samity, Gram Panchayat, village, site name, six-digit PIN and optional paired latitude/longitude. No location masters or Google dependency now. Future Google suggestions should retain manual entry, especially for blocks.
3. **Financial.** Use BigDecimal and DECIMAL(19,2). Sanctioned amount, work order value, received funds, initial expenditure, sanction order number/date and linked document. Proposed balance = received − expenditure. Pending fund = sanctioned − received. Confirm pending release and financial progress formulas before coding.
4. **Timeline.** Work order start, expected and actual completion, progress as-of date, physical and financial progress, reporting frequency, calculated duration and next due date. Status NOT_STARTED, ONGOING, ON_HOLD or COMPLETED. Allow historical ongoing and completed projects. Proposed completed rule requires actual completion date and 100% physical progress. Payments may remain outstanding.
5. **Officers.** Reference existing users. Validate active status and role on assignment. Proposed reporting chain PROJECT_HEAD → EE → AE → JE. Preserve reassignment history.
6. **Documents.** Multiple uploads, document type, title, reference/memo, date, preview/download and authorized removal. Reuse the Step 3 sanction file. Design limit 15 MB per file. Validate file content and format. Planned PDF, DOC/DOCX, XLS/XLSX, JPG and PNG.
7. **Review and submit.** Return all sections and validation errors, allow edits, then submit transactionally. Proposed code format WBAIC-PRJ-2023-0001 uses the selected FY starting year. Use a concurrency-safe yearly sequence and unique constraint. Historical projects must retain real system audit timestamps and appear under their selected FY.

V16 creates project_code_sequences.

## Planned controllers and permissions

Each controller gets its own parent URL. Counts are planning estimates. 61 implemented endpoints, excluding existing authentication and user APIs.

| Controller | Root | Planned operations |
| --- | --- | --- |
| ProjectDraftController (implemented) | /project-drafts | POST create, GET list, GET /{id} resume, DELETE /{id} discard |
| ProjectCreationController (implemented) | /project-creation | Under /{id}, PUT basic-info, locations, financial, timeline, officers. GET review, POST submit |
| ProjectDocumentController (implemented) | /project-documents | Upload/list by project, details/download/remove by project and document ID |
| ProjectController (implemented) | /projects | List/filter and details. Include FY, entry type, CSR, location, status and officer filters |
| ProjectUpdateController (implemented) | /project-updates | Scoped options, five section updates, progress, documents, extension workflow, activity and history |

- CMD and DEVELOPER_ADMIN have global access. Creation, draft documents, master changes and creation dropdowns are restricted to them.
- After submission, PROJECT_HEAD and EE can edit their assigned projects across sections. Supply project-scoped edit options. Protect project code, original creator and creation timestamp.
- AE and JE may view assigned projects, report physical progress, notes and requirements, upload images, request extensions and participate in their review stages.
- Submitted update logs are available to CMD and DEVELOPER_ADMIN through /project-updates/{id}/history.

## Open decisions

- Confirm approval requirements, draft ownership between admins, final code format and post-submission FY changes.
- Confirm the financial progress denominator and pending release formula. Figma shows 35% while expenditure divided by sanction gives 52.8%.
- Confirm whether multiple officers per role are allowed and whether the two extra review-screen roles are needed.
- Confirm the required document types.

## Conventions and verification

Follow existing ApiSuccessResponse, GlobalExceptionHandler, DTOs, mapper and service patterns. Use concise class-level Swagger tags, short operation summaries, bearerAuth and explicit role checks. Check the current active user from the database. Keep migrations incremental and never rewrite applied migrations.

Last selected test run passed 208 tests including standalone MockMvc with mocked service with no failures. Windows PowerShell command from repository root:

```powershell
.\mvnw.cmd -o "-Dtest=*ServiceTest,UserAuthorizationTest,UserServiceImplTest,ProjectDraftControllerTest,ProjectLocationPersistenceTest" test
```

Test-only H2 verifies V18 name backfill, V19 cleanup and refusal on missing copied text and runs V17 with fixture parents for audit tests and verifies activity ordering and versioning using generated tables. It runs V16 in MySQL mode for concurrency, rollback and year isolation. It also verifies document metadata versioning, JDBC file storage, Hibernate officer history, financial and timeline insert/update/clear, location ordering, replacement, clearing and parent version increments using a generated schema. Offline mode assumes cached dependencies. ProjectServiceTest executes listing and visibility SQL on H2 with fixture tables. The selected run did not verify live MySQL migrations, MySQL query behavior, HTTP/JWT integration or the full application context. Verify those separately against an isolated test database. Never put credentials or OTPs in this file.
