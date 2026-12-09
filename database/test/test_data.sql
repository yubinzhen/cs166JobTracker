INSERT INTO Users (userID, name, email, degree) VALUES
    (1, 'Wesley Smith', 'wesley@example.com', 'B.S. Computer Science'),
    (2, 'Maya Lin', 'maya@example.com', 'M.S. Data Science'),
    (3, 'Jordan Lee', 'jordan@example.com', NULL),
    (4, 'Samira Diaz', 'samira@example.com', 'B.S. Mathematics');

INSERT INTO Company (companyID, name, location) VALUES
    (1, 'TechNova', 'San Francisco, CA'),
    (2, 'CloudPeak', 'Seattle, WA'),
    (3, 'FinCore', 'New York, NY'),
    (4, 'BioSpark', 'San Diego, CA');

INSERT INTO JobPosting (jobID, position, postingDate, compID) VALUES
    (1, 'Software Engineer', '2026-09-01', 1),
    (2, 'Data Engineer', '2026-09-05', 1),
    (3, 'Product Analyst', '2026-09-10', 2),
    (4, 'DevOps Engineer', '2026-09-12', 2),
    (5, 'Security Analyst', '2026-09-15', 3);

INSERT INTO Requirement (jobID, requirementNo, skill, citizenship, experience) VALUES
    (1, 1, 'Java', 'US Citizen', '2 years'),
    (1, 2, 'PostgreSQL', NULL, '1 year'),
    (2, 1, 'SQL', NULL, NULL),
    (3, 1, 'Python', 'Work Authorized', '1 year'),
    (5, 1, 'Network Security', 'US Citizen', '3 years');

INSERT INTO Interviewer (interviewerID, name, position, compID) VALUES
    (1, 'Elena Vance', 'Staff Engineer', 1),
    (2, 'Marcus Chen', 'Senior Engineer', 1),
    (3, 'Priya Patel', 'Engineering Manager', 2),
    (4, 'David Kim', 'Principal Architect', 3);

INSERT INTO Applications (appID, applicationDate, status, workArrangement, userID, jobID) VALUES
    (1, '2026-09-18', 'Interviewing', 'Hybrid', 1, 1),
    (2, '2026-09-20', 'Offered', 'Remote', 1, 3),
    (3, '2026-09-21', 'Under Review', 'On-site', 2, 2),
    (4, '2026-09-22', 'Applied', 'Remote', 2, 1),
    (5, '2026-09-24', 'Rejected', 'On-site', 3, 4),
    (6, '2026-09-25', 'Applied', 'Hybrid', 3, 5);

INSERT INTO Review (appID, interviewerID) VALUES
    (1, 1),
    (1, 2),
    (2, 3),
    (3, 1),
    (4, 2),
    (5, 3),
    (6, 4);

INSERT INTO Interview (appID, interviewerID) VALUES
    (1, 1),
    (1, 2),
    (2, 3),
    (3, 1);

INSERT INTO Offer (userID, companyID) VALUES
    (1, 2),
    (2, 1);
