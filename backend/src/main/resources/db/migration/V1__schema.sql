CREATE TABLE app_users (
    username varchar(50) PRIMARY KEY,
    password_hash varchar(100) NOT NULL,
    role varchar(20) NOT NULL CHECK (role IN ('VIEWER', 'OPERATOR'))
);
CREATE TABLE stations (
    station_id varchar(30) PRIMARY KEY CHECK (station_id ~ '^EV[0-9]{3}$'),
    name varchar(100) NOT NULL,
    operator varchar(100) NOT NULL,
    connector_type varchar(40) NOT NULL,
    power_kw numeric(7,2) NOT NULL CHECK (power_kw BETWEEN 1 AND 400),
    latitude numeric(12,8) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude numeric(12,8) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    status varchar(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE','IN_USE','OFFLINE')),
    status_changed_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version bigint NOT NULL DEFAULT 0
);
-- Local Indian wall-clock times from the source file (no timezone conversion).
CREATE TABLE charging_sessions (
    session_id varchar(40) PRIMARY KEY,
    station_id varchar(30) NOT NULL REFERENCES stations(station_id),
    start_time timestamp NOT NULL,
    end_time timestamp NOT NULL CHECK (end_time > start_time),
    energy_kwh numeric(14,4) NOT NULL CHECK (energy_kwh > 0),
    amount_inr numeric(14,2) NOT NULL CHECK (amount_inr >= 0)
);
CREATE TABLE job_runs (
    id bigserial PRIMARY KEY,
    started_at timestamptz NOT NULL,
    ended_at timestamptz NOT NULL,
    stations_changed integer NOT NULL,
    outcome varchar(20) NOT NULL DEFAULT 'SUCCESS'
);
CREATE INDEX ix_stations_operator ON stations(operator);
CREATE INDEX ix_stations_connector ON stations(connector_type);
CREATE INDEX ix_stations_power ON stations(power_kw);
CREATE INDEX ix_stations_stuck ON stations(status_changed_at) WHERE status = 'IN_USE';
CREATE INDEX ix_sessions_start_station ON charging_sessions(start_time, station_id);
CREATE INDEX ix_sessions_station ON charging_sessions(station_id);
CREATE INDEX ix_job_runs_started ON job_runs(started_at DESC);
