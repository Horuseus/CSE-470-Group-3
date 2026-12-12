# Bunon (বুনন)

A web platform that lets handloom weavers and cooperatives in Bangladesh sell directly to customers, cutting out middlemen for fairer profits. Customers can verify product authenticity through QR passports.

## Features

- Weaver onboarding, admin verification, and craft seals
- Product listings, design registry (AI look-alike detection), and QR passports
- Custom orders with quotes from matched weavers and staged payments
- Cooperative group buying, micro-loans, and revenue sharing
- Courier tracking and dispute management

## Tech Stack

Spring Boot (Java 17+), Spring MVC, Spring Data JPA, Spring Security, Thymeleaf, Bootstrap, MySQL 8, Maven, Python FastAPI (AI service)

## Run

```bash
git clone https://github.com/USER/REPO.git
cd REPO
mvn spring-boot:run
```

Requires Java 17+, MySQL 8, and Python 3.10+ (for the FastAPI service).

### AI similarity service (optional)

The design registry works without it, but the AI check needs the FastAPI service running:

```bash
cd ai-service
pip install -r requirements.txt
uvicorn main:app --port 8000
```

See `ai-service/README.md` for details.

## Team (CSE470, Section 02)

- MD. Fahim Abdullah Kayfe Khan (24101232)
- MD. Solaiman Sache (24101031)
- Tahmeed Labib Khan Majlis (24101513)
- Md. Monkasir Noor Siam (24101238)
