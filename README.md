# AWS CardDemo, modernized to Java by Imogen

This repository contains a version of
[AWS CardDemo](https://github.com/aws-samples/aws-mainframe-modernization-carddemo),
rewritten in Java by Mechanical Orchard, Inc. using
[Imogen](https://www.mechanical-orchard.com), Mechanical Orchard's platform for
modernizing mainframe applications.

How Imogen modernized this application is described at
[how.mechanical-orchard.com](https://how.mechanical-orchard.com/).

## What is in the repository

The rewrite covers all seventeen online (CICS) screens and all ten batch jobs that
contain CardDemo's business logic. CardDemo's other batch jobs run only standard
IBM utilities to set up, load, back up and sort files, work that a modern platform
does with its own tools rather than with application code.

```
aws-carddemo-batch/     the ten batch jobs
aws-carddemo-web/       the seventeen online screens
docs/                   requirements; notes per screen; known differences
scripts/                builds the original screens for the screen tests
pom.xml                 the Maven build for both modules
```

Each module has its own README with a guide to its code and tests:
[batch jobs](aws-carddemo-batch/README.md) and
[online screens](aws-carddemo-web/README.md).

The branch
[`change-last-account-requirement`](../../compare/main...change-last-account-requirement)
shows how the code can be adapted after modernization.

## Contact

To see Imogen work on your own application, contact
[Mechanical Orchard](https://www.mechanical-orchard.com).

## License

Modified and newly added material is Copyright 2026 Mechanical Orchard, Inc. and is
made available under the Apache License, Version 2.0. This repository is not
affiliated with, sponsored by, or endorsed by Amazon.com, Inc. or Amazon Web
Services, Inc. "AWS," "Amazon," and related names are used solely to describe the
origin of the original work, consistent with Section 6 of the Apache License 2.0.
