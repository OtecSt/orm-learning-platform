"""Run the learning workflow against a running application."""

import base64
import json
import os
from datetime import datetime, timedelta, timezone
from urllib.error import HTTPError
from urllib.request import Request, urlopen
from uuid import uuid4

BASE_URL = os.environ.get("BASE_URL", "http://localhost:8080")


def call(method, path, body=None, expected=200, credentials=None, anonymous=False):
    request = Request(BASE_URL + "/api/" + path, method=method)
    if not anonymous:
        email, password = credentials or (
            os.environ["BOOTSTRAP_ADMIN_EMAIL"], os.environ["BOOTSTRAP_ADMIN_PASSWORD"]
        )
        value = base64.b64encode(f"{email}:{password}".encode()).decode()
        request.add_header("Authorization", f"Basic {value}")
    if body is not None:
        request.add_header("Content-Type", "application/json")
        request.data = json.dumps(body).encode()
    try:
        response = urlopen(request, timeout=15)
    except HTTPError as error:
        response = error
    with response:
        raw = response.read().decode()
        assert response.status == expected, f"{method} {path}: {response.status} {raw}"
        return json.loads(raw) if raw else None


def create(path, body):
    return call("POST", path, body, 201)["id"]


def main():
    call("GET", "courses", expected=401, anonymous=True)
    student_email = f"{uuid4()}@example.test"
    student_password = str(uuid4())
    registered = call("POST", "auth/register", {
        "name": "Registered", "email": student_email, "password": student_password, "role": "ADMIN",
    }, 201, anonymous=True)
    assert registered["role"] == "STUDENT"
    credentials = (student_email, student_password)
    assert call("GET", "auth/me", credentials=credentials)["id"] == registered["id"]
    call("GET", "users", expected=403, credentials=credentials)
    teacher_email = f"{uuid4()}@example.test"
    teacher_password = str(uuid4())
    teacher = create("users", {
        "name": "Teacher", "email": teacher_email, "role": "TEACHER", "password": teacher_password,
    })
    teacher_credentials = (teacher_email, teacher_password)
    student = create("users", {"name": "Student", "email": f"{uuid4()}@example.test", "role": "STUDENT"})
    create("profiles", {"userId": student, "bio": "Learning JPA", "avatarUrl": ""})
    category = create("categories", {"name": str(uuid4())})
    course = create("courses", {
        "title": "Acceptance course", "description": "ORM workflow",
        "categoryId": category, "teacherId": teacher, "startDate": "2030-01-01",
    })
    course_update = {
        "title": "Updated by teacher", "description": "ORM workflow",
        "categoryId": category, "teacherId": teacher, "startDate": "2030-01-01",
    }
    call("PUT", f"courses/{course}", course_update, credentials=teacher_credentials)
    call("PUT", f"courses/{course}", course_update, 403, credentials=credentials)
    module = create("modules", {"courseId": course, "title": "Module", "orderIndex": 1})
    lesson = create("lessons", {
        "moduleId": module, "title": "Lesson", "content": "Hibernate",
        "videoUrl": "", "orderIndex": 1,
    })
    tag = create("tags", {"name": str(uuid4())})
    call("PUT", f"courses/{course}/tags", {"tagIds": [tag]}, 204)
    tree = call("GET", f"courses/{course}/structure")
    assert len(tree["modules"][0]["lessons"]) == 1 and tree["tagIds"] == [tag]

    call("POST", f"courses/{course}/enrollments", {"studentId": student}, 403, credentials=credentials)
    call("POST", f"courses/{course}/enrollments", {"studentId": student}, 201)
    call("POST", f"courses/{course}/enrollments", {"studentId": student}, 409)
    assignment = create("assignments", {
        "lessonId": lesson, "title": "Homework", "description": "Implement Enrollment",
        "dueDate": (datetime.now(timezone.utc) - timedelta(days=1)).isoformat(), "maxScore": 100,
    })
    work = create(f"assignments/{assignment}/submissions", {"studentId": student, "content": "My solution"})
    call("POST", f"assignments/{assignment}/submissions", {"studentId": student, "content": "Duplicate"}, 409)
    call("PUT", f"submissions/{work}/grade", {"teacherId": student, "score": 90, "feedback": "Invalid actor"}, 403)
    call("PUT", f"submissions/{work}/grade", {"teacherId": teacher, "score": 90, "feedback": "Accepted"}, credentials=teacher_credentials)
    call("PUT", f"submissions/{work}/grade", {"teacherId": teacher, "score": 95, "feedback": "Rechecked"})
    changes = call("GET", f"submissions/{work}/grade-history")
    assert len(changes) == 2 and changes[1]["previousScore"] == 90
    assert changes[0]["actorId"] == teacher
    assert changes[1]["actorId"] == call("GET", "auth/me")["id"]
    history = call("GET", f"users/{student}/submissions")
    assert history[0]["score"] == 95 and history[0]["late"]

    quiz = create("quizzes", {"moduleId": module, "title": "ORM quiz"})
    question = create("questions", {"quizId": quiz, "text": "Entity annotation?", "type": "SINGLE_CHOICE"})
    correct = create("answer-options", {"questionId": question, "text": "@Entity", "correct": True})
    create("answer-options", {"questionId": question, "text": "@Service", "correct": False})
    assert "correct" not in json.dumps(call("GET", f"quizzes/{quiz}/paper"))
    result = call("POST", f"quizzes/{quiz}/attempts", {
        "studentId": student, "answers": {str(question): [correct]},
    }, 201)
    assert result["score"] == 100
    assert len(call("GET", f"users/{student}/quiz-results")) == 1
    call("POST", "questions", {"quizId": quiz, "text": "Late edit", "type": "SINGLE_CHOICE"}, 409)
    create("reviews", {"courseId": course, "studentId": student, "rating": 5, "comment": "Useful course"})
    call("DELETE", f"courses/{course}", expected=409)
    call("DELETE", f"courses/{course}/enrollments/{student}", expected=204)
    call("POST", f"assignments/{assignment}/submissions", {"studentId": student, "content": "Inactive"}, 403)

    call("GET", "courses/999999999", expected=404)
    call("POST", "users", {"name": "", "email": "invalid", "role": "STUDENT"}, 400)
    with urlopen(BASE_URL + "/v3/api-docs", timeout=10) as response:
        assert "/api/quizzes/{quizId}/attempts" in json.load(response)["paths"]
    print("OK: catalog, relationships, enrollment, homework, grading, quiz, reviews, validation and OpenAPI")


if __name__ == "__main__":
    main()
