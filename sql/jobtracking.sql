DROP TABLE IF EXISTS Review       CASCADE;
DROP TABLE IF EXISTS Interview    CASCADE;
DROP TABLE IF EXISTS Offer        CASCADE;
DROP TABLE IF EXISTS Requirement  CASCADE;
DROP TABLE IF EXISTS Applications  CASCADE;
DROP TABLE IF EXISTS Interviewer  CASCADE;
DROP TABLE IF EXISTS JobPosting   CASCADE;
DROP TABLE IF EXISTS Company      CASCADE;
DROP TABLE IF EXISTS Users      CASCADE;

-- entities --

CREATE TABLE Users (
    userID numeric(9,0) PRIMARY KEY,
    name text NOT NULL,
    email text NOT NULL UNIQUE,
    degree text,

    CHECK (email ~ '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

CREATE TABLE Company (
    companyID numeric(9,0) PRIMARY KEY,
    name text NOT NULL,
    location text NOT NULL
);

CREATE TABLE JobPosting (
    jobID numeric(9,0) PRIMARY KEY,
    position text NOT NULL,
    postingDate DATE NOT NULL,
    compID numeric(9,0) NOT NULL,

    FOREIGN KEY (compID)
        REFERENCES Company(companyID)
);

CREATE TABLE Applications (
    appID numeric(9,0) PRIMARY KEY,
    applicationDate DATE NOT NULL,

    status text NOT NULL
        CHECK (status IN (
            'Applied',
            'Under Review',
            'Interviewing',
            'Offered',
            'Rejected',
            'Withdrawn'
        )),

    workArrangement text NOT NULL
        CHECK (workArrangement IN (
            'Remote',
            'Hybrid',
            'On-site'
        )),

    userID numeric(9,0) NOT NULL,
    jobID numeric(9,0) NOT NULL,

    FOREIGN KEY (userID)
        REFERENCES Users(userID),

    FOREIGN KEY (jobID)
        REFERENCES JobPosting(jobID)
);

CREATE TABLE Interviewer (
    interviewerid numeric(9,0) PRIMARY KEY,
    name text NOT NULL,
    position text NOT NULL,
    compID numeric(9,0) NOT NULL,

    FOREIGN KEY (compID)
        REFERENCES Company(companyID)
);

-- weak entity --

CREATE TABLE Requirement (
    jobID numeric(9,0) NOT NULL,
    requirementNo numeric(3,0) NOT NULL,
    skill text NOT NULL,
    citizenship text,
    experience text,

    PRIMARY KEY (jobID, requirementNo),

    FOREIGN KEY (jobID)
        REFERENCES JobPosting(jobID)
        ON DELETE CASCADE
);

-- relationships --

CREATE TABLE Offer (
    userid numeric(9,0) NOT NULL,
    companyid numeric(9,0) NOT NULL,

    PRIMARY KEY (userid, companyid),

    FOREIGN KEY (userid)
        REFERENCES Users(userID),

    FOREIGN KEY (companyid)
        REFERENCES Company(companyID)
);

CREATE TABLE Interview (
    appID numeric(9,0) NOT NULL,
    interviewerID numeric(9,0) NOT NULL,

    PRIMARY KEY (appID, interviewerID),

    FOREIGN KEY (appID)
        REFERENCES Applications(appID),

    FOREIGN KEY (interviewerID)
        REFERENCES Interviewer(interviewerid)
);

CREATE TABLE Review (
    appid numeric(9,0) NOT NULL,
    interviewerid numeric(9,0) NOT NULL,

    PRIMARY KEY (appid, interviewerid),

    FOREIGN KEY (appid)
        REFERENCES Applications(appID),

    FOREIGN KEY (interviewerid)
        REFERENCES Interviewer(interviewerid)
);

-- indexes --

CREATE INDEX IF NOT EXISTS idx_jobposting_company
ON JobPosting(compID);

CREATE INDEX IF NOT EXISTS idx_applications_user
ON Applications(userID);

CREATE INDEX IF NOT EXISTS idx_applications_job
ON Applications(jobID);

CREATE INDEX IF NOT EXISTS idx_interviewer_company
ON Interviewer(compID);

CREATE INDEX IF NOT EXISTS idx_requirement_job
ON Requirement(jobID);

CREATE INDEX IF NOT EXISTS idx_offer_company
ON Offer(companyid);

CREATE INDEX IF NOT EXISTS idx_interview_interviewer
ON Interview(interviewerID);

CREATE INDEX IF NOT EXISTS idx_review_interviewer
ON Review(interviewerid);
