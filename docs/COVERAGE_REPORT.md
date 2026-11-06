# Coverage Report

_Generated from target/site/jacoco/jacoco.csv of the last run (2026-11-06 18:57). Do not edit by hand._

## Overall coverage

**Overall JaCoCo coverage (all automated tests)**

| Counter | Covered | Missed | Total | Coverage |
|---|---|---|---|---|
| Instruction | 13,357 | 334 | 13,691 | 97.6% |
| Branch | 1,140 | 88 | 1,228 | 92.8% |
| Line | 2,223 | 46 | 2,269 | 98.0% |
| Complexity | 994 | 122 | 1,116 | 89.1% |
| Method | 464 | 34 | 498 | 93.2% |

## Threshold verification

**Coverage thresholds enforced by mvn verify**

| Metric | Required | Achieved | Status |
|---|---|---|---|
| Line coverage | >= 80% | 98.0% | Met |
| Branch coverage | >= 75% | 92.8% | Met |

## Coverage by package

**Line and branch coverage per package**

| Package | Classes | Lines | Line % | Branches | Branch % |
|---|---|---|---|---|---|
| com.fpms.config | 10 | 288/292 | 98.6% | 92/104 | 88.5% |
| com.fpms.domain | 17 | 125/125 | 100.0% | 31/35 | 88.6% |
| com.fpms.dto | 51 | 50/51 | 98.0% | 0/0 | n/a |
| com.fpms.exception | 3 | 24/38 | 63.2% | 1/2 | 50.0% |
| com.fpms.security | 5 | 103/103 | 100.0% | 56/58 | 96.6% |
| com.fpms.service | 23 | 1529/1541 | 99.2% | 943/1001 | 94.2% |
| com.fpms.web | 4 | 104/119 | 87.4% | 17/28 | 60.7% |

| Package | Line % | Branch % |
|---|---|---|
| config | 98.6 | 88.5 |
| domain | 100.0 | 88.6 |
| dto | 98.0 | 0.0 |
| exception | 63.2 | 50.0 |
| security | 100.0 | 96.6 |
| service | 99.2 | 94.2 |
| web | 87.4 | 60.7 |

_Line and branch coverage per package_

_The full interactive report (per class, per method, with highlighted source lines) is produced at target/site/jacoco/index.html by the same build. The figures above are copied from target/site/jacoco/jacoco.csv of the reported run._

## Classes with the most missed branches

**Top 10 classes by missed branches**

| Class | Lines covered | Branches covered | Branches missed |
|---|---|---|---|
| service.ImageStorageService | 38/41 | 44/58 | 14 |
| service.UserAdminService | 99/101 | 52/64 | 12 |
| service.PitchService | 187/188 | 159/168 | 9 |
| web.AdminController | 53/66 | 12/20 | 8 |
| config.DemoDataSeeder | 239/242 | 83/90 | 7 |
| service.PricingService | 113/113 | 88/94 | 6 |
| config.CoreConfig | 6/7 | 4/8 | 4 |
| service.ScheduleService | 147/147 | 96/100 | 4 |
| service.BookingService | 266/268 | 127/130 | 3 |
| domain.PricingRule | 11/11 | 7/10 | 3 |
