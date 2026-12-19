# Our Commitment to Security

The Activiti team at Hyland takes the security of our software seriously. We appreciate your efforts to responsibly disclose your findings and will make every effort to acknowledge your contributions.

## Reporting a Vulnerability

Please _do NOT report security vulnerabilities in public_ (GitHub issues, pull requests, discussions or social media).

### How to Report

Eligible security researchers should report vulnerabilities through our [HackerOne reporting platform](https://hackerone.com/18eabc29-761d-4062-8376-5298660ac9d8/embedded_submissions/new?locale=en). Review [Hyland's guidelines](https://hackerone.com/hyland_software) for reporter eligibility and program scope. Hyland customers and channel partners must submit vulnerabilities through Hyland Community instead.

### What Happens After You Report

1. Acknowledgment

- We confirm receipt of your report
- We may ask clarifying questions

2. Validation

- We reproduce the issue
- We assess the severity and impact
- We determine affected versions

3. Development

- We develop a fix
- We create test cases
- We validate the fix internally

4. Disclosure

- We coordinate with you on disclosure timing
- We prepare a security advisory
- We release the fix

5. Public Disclosure

- We publish a security advisory
- We credit you (if you wish)
- We notify affected users

## Coordinated Disclosure

We follow responsible disclosure practices:

### Our Commitment

- We will keep you informed throughout the process
- We will credit you in the security advisory (if you wish)
- We will work with you on the disclosure timeline
- We will not take legal action against security researchers who:
  - Act in good faith
  - Follow this policy
  - Do not compromise user data or privacy

### Our Request

Please allow us:

- Adequate time to fix the vulnerability before public disclosure
- The opportunity to coordinate on disclosure timing
- The ability to prepare mitigations and user notifications

### Typical Disclosure Timeline

- 90 days: Standard disclosure timeline after initial report
- Shorter: For critical vulnerabilities actively exploited
- Longer: By mutual agreement for complex issues

## Scope

### In Scope

Security vulnerabilities in:

- Activiti core code (process engine, API, Spring integration and Spring Boot starters)
- Official Activiti Cloud components
- Official Activiti Docker images
- Activiti REST APIs
- Activiti authentication and authorization
- Activiti data handling and storage

### Out of Scope

The following are generally NOT considered security vulnerabilities:

- Issues in third-party dependencies (please report them to the dependency maintainer)
- Social engineering attacks
- Denial of service requiring excessive resources
- Issues requiring physical access to the server
- Issues already known and documented
- Theoretical vulnerabilities without proof of concept

## Testing Guidelines

When testing for vulnerabilities, please:

- DO: Use your own test instances
- DO: Stop when you've proven the vulnerability exists
- DO: Respect rate limits and system resources
- DO: Clean up after testing (remove test data, accounts, etc.)
- DON'T: Test against production systems you don't own
- DON'T: Access, modify, or delete data belonging to others
- DON'T: Perform attacks that could harm availability
- DON'T: Use automated scanners without permission
- DON'T: Exploit a vulnerability beyond demonstrating it exists

## Security Best Practices

While using Activiti, we recommend:

### For Deployment

- Keep Activiti updated to the latest stable version
- Use strong, unique passwords for all accounts
- Enable HTTPS/TLS for all communications
- Regularly backup your data
- Monitor logs for suspicious activity
- Apply the principle of least privilege
- Keep underlying infrastructure updated (OS, Java, database)

### For Configuration

- Review and harden default configurations
- Disable unnecessary features and endpoints
- Use environment variables for secrets (never hardcode)
- Enable audit logging
- Configure appropriate rate limiting
- Use a Web Application Firewall (WAF) where appropriate

### For Development

Follow secure coding practices

- Validate and sanitize all inputs, including process variables and expressions
- Use parameterized queries (prevent SQL injection)
- Implement proper authentication and authorization
- Handle errors securely (don't expose sensitive info)
- Keep dependencies updated

## Security Advisories

We publish security advisories for all resolved vulnerabilities:

### Where to Find Advisories

- [GitHub Security Advisories](https://github.com/Activiti/Activiti/security)

### Advisory Format

Each advisory includes:

- CVE Identifier: When applicable
- Severity Rating: Using CVSS score
- Affected Versions: Which versions are vulnerable
- Description: What the vulnerability allows
- Fixed Versions: Which versions contain the fix
- Workarounds: Temporary mitigations (if available)
- Credits: Recognition of the reporter

### Monitoring Advisories

To check for newly published security advisories:

- Review our [GitHub Security Advisories](https://github.com/Activiti/Activiti/security/advisories) regularly.

## Recognition

We believe in recognizing the valuable work of security researchers:

### Hall of Fame

We maintain a [Security Researchers Hall of Fame](https://hackerone.com/hyland_software/thanks) acknowledging contributors who have responsibly disclosed vulnerabilities.

### What You Get

- Public Recognition: listed in our Hall of Fame (if you wish)
- CVE Credit: named in the CVE and security advisory
- Direct Communication: with our security team
- Early Notification: of the fix before public disclosure

### What We Don't Offer

- We do not currently offer a bug bounty program
- We do not provide financial rewards
- We cannot guarantee job opportunities

## Legal

### Safe Harbor

Hyland supports security research and wants security researchers to feel comfortable reporting vulnerabilities. We will not pursue civil or criminal action, or send notice to law enforcement for accidental or good faith violations of this policy. We consider security research conducted consistent with this policy to be:

- Authorized concerning any application of anti-hacking laws
- Exempt from restrictions in our Terms of Service that would interfere with research
- Lawful, helpful to security, and conducted in good faith

You must:

- Comply with this policy
- Act in good faith
- Not intentionally harm users or Hyland
- Not access, modify, or exfiltrate data beyond what is necessary to demonstrate the vulnerability

## Terms & Conditions

By participating in our vulnerability disclosure program, you agree that:

- You will not exploit the vulnerability beyond the minimum necessary to prove it exists
- You will report vulnerabilities privately and will not disclose them publicly until we have had adequate time to address them
- You will comply with all applicable laws
- Submissions and personal information are handled according to [Hyland's vulnerability disclosure policy](https://hackerone.com/hyland_software) and [Privacy Policy](https://www.hyland.com/en/legal/privacy-policy)

## Resources

- [OWASP Top Ten](https://owasp.org/www-project-top-ten/)
- [Common Vulnerabilities and Exposures (CVE)](https://cve.mitre.org/)
- [Common Vulnerability Scoring System (CVSS)](https://www.first.org/cvss/)
- [HackerOne Disclosure Guidelines](https://www.hackerone.com/disclosure-guidelines)

Thank you for helping keep Activiti and our users safe!
