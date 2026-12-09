--application history--

SELECT
    u.userID,
    u.name AS user_name,
    a.appID,
    a.applicationDate,
    a.status,
    a.workArrangement,
    j.position,
    c.name AS company_name
FROM Users u
JOIN Applications a ON u.userID = a.userID
JOIN JobPosting j ON a.jobID = j.jobID
JOIN Company c ON j.compID = c.companyID
ORDER BY u.userID, a.applicationDate DESC;

--companies ranked by # of apps--

SELECT
    c.companyID,
    c.name AS company_name,
    COUNT(a.appID) AS total_applications
FROM Company c
LEFT JOIN JobPosting j ON c.companyID = j.compID
LEFT JOIN Applications a ON j.jobID = a.jobID
GROUP BY c.companyID, c.name
ORDER BY total_applications DESC;

--job postings w/o requirements--
SELECT
    j.jobID,
    j.position,
    c.name AS company_name
FROM JobPosting j
JOIN Company c ON j.compID = c.companyID
WHERE NOT EXISTS (
    SELECT *
    FROM Requirement r
    WHERE r.jobID = j.jobID
);

--apps w/o interviews--

SELECT
    a.appID,
    a.userID,
    a.jobID,
    a.applicationDate,
    a.status
FROM Applications a
WHERE NOT EXISTS (
    SELECT *
    FROM Interview i
    WHERE i.appID = a.appID
);

--interviewer activity--

SELECT
    i.interviewerid,
    i.name AS interviewer_name,
    i.position,
    COUNT(DISTINCT iw.appID) AS total_interviews,
    COUNT(DISTINCT r.appid) AS total_reviews
FROM Interviewer i
LEFT JOIN Interview iw ON i.interviewerid = iw.interviewerID
LEFT JOIN Review r
    ON i.interviewerid = r.interviewerid
GROUP BY
    i.interviewerid,
    i.name,
    i.position
ORDER BY total_interviews DESC, total_reviews DESC;

--companies where every job posting has at least one requirement--
SELECT
    c.companyID,
    c.name AS company_name
FROM Company c
WHERE EXISTS (
    SELECT *
    FROM JobPosting j
    WHERE j.compID = c.companyID
)
AND NOT EXISTS (
    SELECT *
    FROM JobPosting j
    WHERE j.compID = c.companyID
    AND NOT EXISTS (
        SELECT *
        FROM Requirement r
        WHERE r.jobID = j.jobID
    )
);