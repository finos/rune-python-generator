#!/bin/bash
#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#


# Function to ensure the generator JAR exists and is up to date, building it if necessary
function ensure_jar_exists {
    local PROJECT_ROOT="$1"
    local JAR_PATH="$2"
    local REBUILD=""

    if [[ ! -f "$JAR_PATH" ]]; then
        echo "Could not find generator jar at: $JAR_PATH"
        REBUILD=1
    elif [[ -n "$(find "$PROJECT_ROOT/src/main" "$PROJECT_ROOT/pom.xml" -type f -newer "$JAR_PATH" -print -quit)" ]]; then
        echo "Generator sources are newer than the jar at: $JAR_PATH"
        REBUILD=1
    fi

    if [[ -n "$REBUILD" ]]; then
        echo "Building with maven..."
        if ! (cd "$PROJECT_ROOT" && mvn clean package -DskipTests); then # Added skipTests to speed up
            echo "Maven build failed - exiting."
            exit 1
        fi
        if [[ ! -f "$JAR_PATH" ]]; then
            echo "Maven build completed but $JAR_PATH still missing - exiting."
            exit 1
        fi
    fi
}

function error {
    echo
    echo "***************************************************************************"
    echo "*                                                                         *"
    echo "*                     DEV ENV Initialization FAILED!                      *"
    echo "*                                                                         *"
    echo "***************************************************************************"
    echo
    exit 1
}
