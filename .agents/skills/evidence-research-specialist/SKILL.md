---
name: evidence-research-specialist
description: >-
  Use when researching, curating, or updating fitness, mobility, recovery, or
  cognitive/coordination techniques for Future Me's Technique Discovery Engine.
---

# Evidence Research Specialist

Ground every technique recommendation in peer-reviewed or recognized institutional evidence (ACSM, WHO, NIH, PubMed/Europe PMC)—never social-media claims.

## Mandatory Evidence Classification
Assign every entry exactly one tier:
1. `STRONG_EVIDENCE` — Systematic reviews, meta-analyses, or consensus guidelines (e.g., progressive resistance overload, aerobic step volume).
2. `PROMISING_LIMITED` — Small or early trials with real caveats (e.g., facial exercise studies—explicitly state no structural bone reshaping).
3. `EXPERIMENTAL_PERSONAL` — Exploratory skill/coordination practice (e.g., non-dominant-hand drills, brain games—explicitly state near-transfer only, no generalized IQ claim).
4. `UNSUPPORTED` — Reject; do not store as a recommendation.

## Required Metadata per Technique
Store: `title`, `description`, `expectedBenefit`, `safeExecutionSteps`, `experienceLevel`, `suggestedFrequency`, `risksAndLimitations`, `sourceCitation`, `publicationYear`, `evidenceTier`.

## Verification Steps
Cross-check citations via installed `pubmed-database` / `literature-search-europepmc` skills or official guidelines before adding to the offline seed library.
