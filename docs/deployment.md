# Качване и Kubernetes

[Към README](../README.md) · [Архитектура](architecture.md)

```mermaid
flowchart LR
    Push["git push към main"] --> Test["Build and test<br/>./mvnw verify"]
    Test --> Images["Containerize and push<br/>два образа с таг от commit SHA"]
    Images --> Registry[("GitHub Container<br/>Registry")]
    Images --> Deploy["Deploy to Kubernetes<br/>runner на лаптопа"]
    Deploy --> Cluster["Docker Desktop<br/>Kubernetes"]
    Registry --> Cluster
```

## Контейнери

| Контейнер | Образ | Бележка |
| --- | --- | --- |
| `frontend` | [собствен](../frontend/Dockerfile) върху `nginxinc/nginx-unprivileged` | Дава страницата и препраща `/api` към backend-а. |
| `backend` | [собствен](../backend/Dockerfile), multi-stage | Maven компилира в първия етап. В крайния образ има само JRE и един jar. |
| `database` | официалният `postgres:18-alpine` | |

Двата собствени образа работят с потребител без root права. `.dockerignore` пази ненужните файлове извън тях.

`docker-compose.yml` вдига същите три контейнера за локална работа. Базата е в мрежа `data` само с backend-а, а frontend-ът е в мрежа `web` и не я вижда. Данните са във volume `database-data`.

## Клъстерът

Всичко е в namespace `echo12`, а манифестите са в [`k8s/`](../k8s).

| Обект | Защо е такъв |
| --- | --- |
| Deployment `frontend`, 2 копия | Няма състояние. Докато едното копие се обновява, другото работи. |
| Deployment `backend`, 1 копие | Започнатата игра е в паметта му. |
| StatefulSet `database` | Подът има постоянно име `database-0` и постоянен диск. |
| Service `frontend`, LoadBalancer | Единственият вход отвън: <http://localhost>. |
| Service `backend` и `database`, ClusterIP | Достъпни са само вътре в клъстера, по име. |
| ConfigMap `echo12-config` | Адрес, порт, име и потребител на базата. |
| Secret `echo12-secret` | Паролата на базата. |
| PersistentVolume и PersistentVolumeClaim | Файловете на PostgreSQL остават, когато Подът изчезне. |

**Проби.** Kubernetes изпраща трафик към новото копие на backend-а чак когато то е свързано с базата, и рестартира копие, което е спряло да отговаря.

**Парола.** В хранилището няма парола, само [примерен файл](../k8s/secret.example.yaml). Истинската е в GitHub Secrets, а pipeline-ът създава от нея Secret в клъстера. Локално тя е в `.env`, който Git игнорира.

## Pipeline

[`pipeline.yml`](../.github/workflows/pipeline.yml) тръгва при всеки push към `main`.

1. **Build and test.** Компилира и пуска всички тестове. Грешка тук спира всичко нататък.
2. **Containerize and push.** Прави двата образа паралелно и ги качва с таг от commit SHA.
3. **Deploy to Kubernetes.** Прилага манифестите с точно тези образи и чака обновяването да приключи.

Тагът от SHA показва от кой commit идва всеки Под. `latest` е само за удобство и не се използва в клъстера.

При pull request се изпълнява само първата стъпка.

Образите са частни. Клъстерът ги тегли с ключ, който GitHub дава само за времето на качването, затова на лаптопа не остава постоянен ключ. Изтеглените образи остават в клъстера. Ако бъдат изтрити, стъпката Deploy се пуска отново.

**Runner.** Първите две стъпки са на машини на GitHub. Третата е на self-hosted runner на лаптопа, защото само той вижда локалния клъстер. Хранилището е публично, затова runner-ът се включва само при нужда, изпълнява само качване от `main`, а pull request от външен човек чака одобрение. Когато е изключен, качването чака на опашка до 24 часа и тръгва, щом го пусна.

## Проверка

```powershell
kubectl get all -n echo12                                   # всичко на едно място
kubectl rollout status deployment/frontend -n echo12        # докъде е обновяването
kubectl logs deployment/backend -n echo12 --tail 50         # логове
kubectl describe pod database-0 -n echo12                   # диск, проби и събития
kubectl exec deployment/backend -n echo12 -- printenv DB_HOST DB_NAME DB_USER   # настройките от ConfigMap
kubectl get deployment -n echo12 -o wide                    # от кой commit са образите
```

Данните преживяват изтриване на Пода на базата:

```powershell
kubectl exec database-0 -n echo12 -- psql -U echo12 -c "SELECT * FROM room_progress"
kubectl delete pod database-0 -n echo12
kubectl wait pod/database-0 -n echo12 --for=condition=Ready --timeout=120s
kubectl exec database-0 -n echo12 -- psql -U echo12 -c "SELECT * FROM room_progress"
```

Предишна версия се връща с `kubectl rollout undo deployment/frontend -n echo12`.
