# TwoWay Coding Challenge
One sentence: what it does.

It is a personal library for AI prompts.

People who use ChatGPT, Claude and similar tools often write good prompts and then lose them. With this app a user can:

Save good prompts in one place
Organize them with tags (like email, coding, study)
Find them fast with search
Copy one with a single click and paste it into an AI tool

## 1. Requirements
### Must
- users create, read, update, and delete prompts
- filter by tags, and copy a prompt to the clipboard.
### Nice to have
- 

## 2. Assumptions
- tag type : e-mail, study, project

## 3. Design
- Data: 
    - id : Unique ID
    - title : string
    - body : string
    - tags []
    - authorID : ID 
    - createdAt / updatedAt
title, body, tags[], authorId, createdAt, updatedAt

- Logic:
 - Auth : Simple email + password
 - Input : body: unique prompt + auth ID, title, tag
     if one of them sissing it should be invaild
        error message, 
     if vaild 
        suc message, add list the prompt with tittle

- Interface (API / UI):
INPUT
 - Body : for prpmpt, + tag, ID, title
 - button save, update
 - timestamps
 OUTPUT
 - prpmpt list with tag folters, 
 
## 4. Test cases
| ID | Case | Input | Expected | Result |
|----|------|-------|----------|--------|
Nomal case : normal message
Varation : different promt
Varation : each case tag - e-mail, study, project
Varation : UPDATE
Varation : SAVE
error : missing ID
error : missing tag
error : missing prompt 
error : missing evrything 
Boundary : prompt < 0
Boundary : prompt > 20,000
Boundary : 0 < title < 200
Boundary : 0 < title < 200
Boundary : 0 < title < 200
Boundary : 0 < tag < 11
Boundary : 0 < tag cha < 30




## 5. How to run / How to test
```bash
npm install
npm start
npm test
```