CREATE TABLE Users (
    userID INTEGER PRIMARY KEY CHECK (userID >= 1 AND userID <= 999999999),
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    degree VARCHAR(100)
);

CREATE TABLE Company (
    companyID INTEGER PRIMARY KEY CHECK (companyID >= 1 AND companyID <= 999999999),
    name VARCHAR(100) NOT NULL,
    location VARCHAR(150) NOT NULL
);

CREATE TABLE JobPosting (
    jobID INTEGER PRIMARY KEY CHECK (jobID >= 1 AND jobID <= 999999999),
    position VARCHAR(100) NOT NULL,
    postingDate DATE NOT NULL,
    compID INTEGER NOT NULL REFERENCES Company(companyID)
);

CREATE TABLE Applications (
    appID INTEGER PRIMARY KEY CHECK (appID >= 1 AND appID <= 999999999),
    applicationDate DATE NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (
        status IN (
            'Applied',
            'Under Review',
            'Interviewing',
            'Offered',
            'Rejected',
            'Withdrawn'
        )
    ),
    workArrangement VARCHAR(20) NOT NULL CHECK (
        workArrangement IN ('Remote', 'Hybrid', 'On-site')
    ),
    userID INTEGER NOT NULL REFERENCES Users(userID),
    jobID INTEGER NOT NULL REFERENCES JobPosting(jobID)
);

CREATE TABLE Interviewer (
    interviewerID INTEGER PRIMARY KEY CHECK (interviewerID >= 1 AND interviewerID <= 999999999),
    name VARCHAR(100) NOT NULL,
    position VARCHAR(100) NOT NULL,
    compID INTEGER NOT NULL REFERENCES Company(companyID)
);

CREATE TABLE Requirement (
    jobID INTEGER NOT NULL REFERENCES JobPosting(jobID) ON DELETE CASCADE,
    requirementNo INTEGER NOT NULL CHECK (requirementNo >= 1 AND requirementNo <= 999),
    skill VARCHAR(100) NOT NULL,
    citizenship VARCHAR(100),
    experience VARCHAR(100),
    PRIMARY KEY (jobID, requirementNo)
);

CREATE TABLE Offer (
    userID INTEGER NOT NULL REFERENCES Users(userID),
    companyID INTEGER NOT NULL REFERENCES Company(companyID),
    PRIMARY KEY (userID, companyID)
);

CREATE TABLE Interview (
    appID INTEGER NOT NULL REFERENCES Applications(appID),
    interviewerID INTEGER NOT NULL REFERENCES Interviewer(interviewerID),
    PRIMARY KEY (appID, interviewerID)
);

CREATE TABLE Review (
    appID INTEGER NOT NULL REFERENCES Applications(appID),
    interviewerID INTEGER NOT NULL REFERENCES Interviewer(interviewerID),
    PRIMARY KEY (appID, interviewerID)
);
