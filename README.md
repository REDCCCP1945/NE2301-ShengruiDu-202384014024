<div align="center">

# NE2301 &nbsp;·&nbsp; Object-Oriented Design

<br>

## 杜晟瑞 &nbsp;·&nbsp; Shengrui Du (StevenDu)

<br>

**陕西理工大学 · 特莱恩工学院 · 2023 级 · 网络工程专业 2301 班**

*Shaanxi University of Technology · Trine Engineering Institute*
*Network Engineering, Class of 2023, Class 2301*

<br>

### 学号 &nbsp;Student ID&nbsp; &nbsp;`202384014024`

</div>

---

## About this repository

This repository is the **NE2301 coursework submission of the student named above**. The class,
the Chinese and English name, and the student ID are stated here at the top level of the
repository, so the author of every folder inside can be identified without opening any file.

| Item |  | Value |
| --- | --- | --- |
| 课程 Course | | NE2301 Object-Oriented Design |
| 班级 Class | | 网络工程专业 2301 班（特莱恩工学院 2023 级） |
| 姓名 Name | | 杜晟瑞 |
| English name | | Shengrui Du — also goes by **StevenDu** |
| 学号 Student ID | | 202384014024 |
| GitHub account | | [REDCCCP1945](https://github.com/REDCCCP1945) |

---

## Contents

| # | Deliverable | Folder | What it contains |
| --- | --- | --- | --- |
| 1 | **Design-pattern study and proof of concept** | [`NE2301_ShengruiDu_StevenDu_202384014024_DesignPattern`](NE2301_ShengruiDu_StevenDu_202384014024_DesignPattern) | Chain of Responsibility, studied from `iluwatar/java-design-patterns` and re-implemented as an original HTTP filter chain in Java 17 |
| 2 | **Course design** | [`ShengruiDu_StevenDu_202384014024_CourseDesign`](ShengruiDu_StevenDu_202384014024_CourseDesign) | Annotated source code, system walkthrough and technical paper for the Qiang Heritage Digital Human knowledge-Q&A system (羌智传承) |
| 3 | **Course practice** | [`ShengruiDu_StevenDu_202384014024_CoursePractice`](ShengruiDu_StevenDu_202384014024_CoursePractice) | Seven self-contained Python exercises, standard library only |

Each folder has its own `README.md` with the full documentation for that deliverable.

---

## Assignment map: design-pattern study (item 1)

The three parts of the assignment and where each one is answered:

| Task | Where it is answered |
| --- | --- |
| 1. Find the repository `iluwatar/java-design-patterns` | Studied the `chain-of-responsibility` module — 8 source files plus the pattern README |
| 2. Choose a pattern, study it, implement an own example as a POC | Pattern: **Chain of Responsibility** (behavioral, GoF). My own example: an HTTP request-filter chain (`auth → rate-limit → validate → cache → backend`) for the heritage Q&A API, not a copy of the reference's Orc King example |
| 3. Push the implementation to GitHub | Folder 1 above, in this repository |

The study notes record what the reference implementation does, why I chose the linked-chain
variant instead of its priority-sorted dispatcher, the participant mapping, real console output,
and the known limitations.

**Verify it in two commands** (needs JDK 17+, no Maven, no dependencies):

```powershell
cd NE2301_ShengruiDu_StevenDu_202384014024_DesignPattern
.\run.ps1 -Test
```

```bash
cd NE2301_ShengruiDu_StevenDu_202384014024_DesignPattern
./run.sh --test
```

Expected result: five demo scenarios printed, then `20 passed, 0 failed, 20 checks`.

---

<div align="center">

**NE2301 · 杜晟瑞 · Shengrui Du (StevenDu) · 202384014024**

</div>
