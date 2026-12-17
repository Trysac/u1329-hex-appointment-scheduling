# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Added hexagonal appointment scheduling: the 1-minute overlap rule with a 10-minute buffer and the 24-hour late-cancellation policy in the domain, `BookAppointment`/`CancelAppointment` use cases with a sealed `BookingResult`, and a Resilience4j calendar adapter (3 retry attempts, breaker opening after 5 failures in a window of 10 calls) that degrades to local storage so no booking is lost.
- Initial project structure from the factory utility template.
